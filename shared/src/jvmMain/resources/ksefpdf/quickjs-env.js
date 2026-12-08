/*
 * Browser APIs the official KSeF visualization bundle (ksef-fe-invoice-converter) expects, for the
 * embedded QuickJS engine used on desktop. QuickJS is a bare ECMAScript engine: no DOM, no Web APIs
 * and no Intl. Only what the bundle needs is provided; anything else stays undefined or throws so
 * that a future bundle needing more fails loudly instead of rendering wrong values.
 *
 * Host functions installed by KsefQuickJs.kt before this script runs:
 *   __hostDelay(ms): Promise                         timer backing setTimeout
 *   __hostFormatDate(epochMs, timeZone, pattern)     java.time formatting for Intl.DateTimeFormat
 *   __hostZoneOffset(epochMs): number                Date#getTimezoneOffset in the host time zone
 *   __hostLocalToEpoch(wallMs): number               epoch of a local wall-clock time given as UTC
 */
"use strict";

(function (g) {
    g.window = g;
    g.self = g;
    // FileSaver (bundled with the library) sniffs the user agent when the bundle loads.
    g.navigator = { userAgent: "Mozilla/5.0 (OpenKSeF desktop; QuickJS)", language: "pl-PL" };
    const noop = () => {};
    g.console = { log: noop, info: noop, warn: noop, error: noop, debug: noop, trace: noop };

    // --- Timers ---------------------------------------------------------------------------------

    let timerSeq = 0;
    const cancelledTimers = new Set();
    g.setTimeout = (callback, ms, ...args) => {
        const id = ++timerSeq;
        const wait = ms > 0 ? g.__hostDelay(ms) : Promise.resolve();
        wait.then(() => {
            if (cancelledTimers.delete(id)) return;
            callback(...args);
        });
        return id;
    };
    g.clearTimeout = (id) => {
        if (id) cancelledTimers.add(id);
    };
    g.queueMicrotask = (callback) => {
        Promise.resolve().then(callback);
    };

    // --- crypto ---------------------------------------------------------------------------------
    // Only reached by the PDF encryption code paths, which the bundle does not use.

    g.crypto = {
        getRandomValues(array) {
            const bytes = new Uint8Array(array.buffer, array.byteOffset, array.byteLength);
            for (let i = 0; i < bytes.length; i++) bytes[i] = Math.floor(Math.random() * 256);
            return array;
        },
    };

    // --- TextEncoder / TextDecoder --------------------------------------------------------------

    function utf8Encode(text) {
        const out = new Uint8Array(text.length * 3);
        let o = 0;
        for (let i = 0; i < text.length; i++) {
            let c = text.charCodeAt(i);
            if (c >= 0xd800 && c < 0xdc00 && i + 1 < text.length) {
                const low = text.charCodeAt(i + 1);
                if (low >= 0xdc00 && low < 0xe000) {
                    c = 0x10000 + ((c - 0xd800) << 10) + (low - 0xdc00);
                    i++;
                }
            }
            if (c < 0x80) {
                out[o++] = c;
            } else if (c < 0x800) {
                out[o++] = 0xc0 | (c >> 6);
                out[o++] = 0x80 | (c & 63);
            } else if (c < 0x10000) {
                out[o++] = 0xe0 | (c >> 12);
                out[o++] = 0x80 | ((c >> 6) & 63);
                out[o++] = 0x80 | (c & 63);
            } else {
                out[o++] = 0xf0 | (c >> 18);
                out[o++] = 0x80 | ((c >> 12) & 63);
                out[o++] = 0x80 | ((c >> 6) & 63);
                out[o++] = 0x80 | (c & 63);
            }
        }
        return out.slice(0, o);
    }

    function codeUnitsToString(units, length) {
        let text = "";
        for (let i = 0; i < length; i += 8192) {
            text += String.fromCharCode.apply(null, units.subarray(i, Math.min(length, i + 8192)));
        }
        return text;
    }

    function utf8Decode(bytes) {
        const units = new Uint16Array(bytes.length);
        let n = 0;
        let i = bytes.length >= 3 && bytes[0] === 0xef && bytes[1] === 0xbb && bytes[2] === 0xbf ? 3 : 0;
        while (i < bytes.length) {
            const c = bytes[i++];
            if (c >= 0xf0) {
                const cp =
                    (((c & 7) << 18) | ((bytes[i] & 63) << 12) | ((bytes[i + 1] & 63) << 6) | (bytes[i + 2] & 63)) -
                    0x10000;
                i += 3;
                units[n++] = 0xd800 + (cp >> 10);
                units[n++] = 0xdc00 + (cp & 0x3ff);
            } else if (c >= 0xe0) {
                units[n++] = ((c & 15) << 12) | ((bytes[i] & 63) << 6) | (bytes[i + 1] & 63);
                i += 2;
            } else if (c >= 0xc0) {
                units[n++] = ((c & 31) << 6) | (bytes[i] & 63);
                i += 1;
            } else {
                units[n++] = c;
            }
        }
        return codeUnitsToString(units, n);
    }

    function utf16Decode(bytes, littleEndian) {
        const bom = littleEndian ? [0xff, 0xfe] : [0xfe, 0xff];
        const start = bytes.length >= 2 && bytes[0] === bom[0] && bytes[1] === bom[1] ? 2 : 0;
        const units = new Uint16Array((bytes.length - start) >> 1);
        for (let i = 0; i < units.length; i++) {
            const first = bytes[start + 2 * i];
            const second = bytes[start + 2 * i + 1];
            units[i] = littleEndian ? (second << 8) | first : (first << 8) | second;
        }
        return codeUnitsToString(units, units.length);
    }

    function toBytes(input) {
        if (input == null) return new Uint8Array(0);
        if (input instanceof Uint8Array) return input;
        if (input instanceof ArrayBuffer) return new Uint8Array(input);
        if (ArrayBuffer.isView(input)) return new Uint8Array(input.buffer, input.byteOffset, input.byteLength);
        throw new TypeError("TextDecoder: unsupported input");
    }

    const ENCODING_ALIASES = {
        utf8: "utf-8",
        "unicode-1-1-utf-8": "utf-8",
        "utf-16": "utf-16le",
        utf16le: "utf-16le",
        utf16be: "utf-16be",
    };

    class TextEncoder {
        get encoding() {
            return "utf-8";
        }

        encode(text = "") {
            return utf8Encode(String(text));
        }
    }

    class TextDecoder {
        constructor(label = "utf-8") {
            const normalized = String(label).trim().toLowerCase();
            this.encoding = ENCODING_ALIASES[normalized] || normalized;
        }

        decode(input) {
            const bytes = toBytes(input);
            switch (this.encoding) {
                case "utf-8":
                    return utf8Decode(bytes);
                case "utf-16le":
                    return utf16Decode(bytes, true);
                case "utf-16be":
                    return utf16Decode(bytes, false);
                default:
                    // ascii / latin1 / windows-1252: used by fontkit for single-byte font tables.
                    return codeUnitsToString(Uint16Array.from(bytes), bytes.length);
            }
        }
    }

    g.TextEncoder = TextEncoder;
    g.TextDecoder = TextDecoder;

    // --- Base64 ---------------------------------------------------------------------------------

    const BASE64 = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";
    g.btoa = (binary) => {
        const text = String(binary);
        let out = "";
        for (let i = 0; i < text.length; i += 3) {
            const a = text.charCodeAt(i);
            const b = i + 1 < text.length ? text.charCodeAt(i + 1) : 0;
            const c = i + 2 < text.length ? text.charCodeAt(i + 2) : 0;
            if (a > 255 || b > 255 || c > 255) throw new RangeError("btoa: character out of range");
            const n = (a << 16) | (b << 8) | c;
            out += BASE64[(n >> 18) & 63] + BASE64[(n >> 12) & 63];
            out += i + 1 < text.length ? BASE64[(n >> 6) & 63] : "=";
            out += i + 2 < text.length ? BASE64[n & 63] : "=";
        }
        return out;
    };
    g.atob = (encoded) => {
        const text = String(encoded).replace(/[^A-Za-z0-9+/]/g, "");
        let out = "";
        for (let i = 0; i < text.length; i += 4) {
            const n =
                (BASE64.indexOf(text[i]) << 18) |
                (BASE64.indexOf(text[i + 1]) << 12) |
                ((BASE64.indexOf(text[i + 2]) & 63) << 6) |
                (BASE64.indexOf(text[i + 3]) & 63);
            out += String.fromCharCode((n >> 16) & 255);
            if (i + 2 < text.length) out += String.fromCharCode((n >> 8) & 255);
            if (i + 3 < text.length) out += String.fromCharCode(n & 255);
        }
        return out;
    };

    // --- Blob / File / FileReader ---------------------------------------------------------------

    class Blob {
        constructor(parts = [], options = {}) {
            const chunks = [];
            let length = 0;
            for (const part of parts) {
                let bytes;
                if (typeof part === "string") bytes = utf8Encode(part);
                else if (part instanceof Blob) bytes = part._bytes;
                else if (part instanceof ArrayBuffer) bytes = new Uint8Array(part);
                else if (ArrayBuffer.isView(part)) bytes = new Uint8Array(part.buffer, part.byteOffset, part.byteLength);
                else bytes = utf8Encode(String(part));
                chunks.push(bytes);
                length += bytes.length;
            }
            const all = new Uint8Array(length);
            let offset = 0;
            for (const chunk of chunks) {
                all.set(chunk, offset);
                offset += chunk.length;
            }
            this._bytes = all;
            this.type = String(options.type || "").toLowerCase();
        }

        get size() {
            return this._bytes.length;
        }

        slice(start = 0, end = this.size, type = "") {
            const blob = new Blob([], { type });
            blob._bytes = this._bytes.slice(start, end);
            return blob;
        }

        arrayBuffer() {
            return Promise.resolve(this._bytes.slice().buffer);
        }

        text() {
            return Promise.resolve(utf8Decode(this._bytes));
        }
    }

    class File extends Blob {
        constructor(parts, name, options = {}) {
            super(parts, options);
            this.name = String(name);
            this.lastModified = options.lastModified || Date.now();
        }
    }

    class FileReader {
        constructor() {
            this.readyState = 0;
            this.result = null;
            this.error = null;
            this.onload = null;
            this.onerror = null;
            this.onloadend = null;
        }

        readAsText(blob, encoding) {
            this._read(() => new TextDecoder(encoding).decode(blob._bytes));
        }

        readAsArrayBuffer(blob) {
            this._read(() => blob._bytes.slice().buffer);
        }

        _read(produce) {
            this.readyState = 1;
            Promise.resolve().then(() => {
                let event;
                try {
                    this.result = produce();
                    event = { type: "load", target: this };
                } catch (e) {
                    this.error = e;
                    event = { type: "error", target: this };
                }
                this.readyState = 2;
                const handler = event.type === "load" ? this.onload : this.onerror;
                if (handler) handler.call(this, event);
                if (this.onloadend) this.onloadend.call(this, event);
            });
        }
    }

    g.Blob = Blob;
    g.File = File;
    g.FileReader = FileReader;

    // --- Local time -----------------------------------------------------------------------------
    // QuickJS on Windows applies the *current* daylight-saving offset to every date, so local time
    // is an hour off for dates in the other half of the year. Local-time reads, offset-less parsing
    // and the multi-argument constructor go through the host's time zone rules instead (on every OS,
    // so there is one code path). Setters and toString() keep the engine's behaviour; the bundle
    // does not use them for anything it renders.

    const NativeDate = Date;
    const nativeProto = NativeDate.prototype;
    const LOCAL_DATE_TIME = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})(?::(\d{2})(?:\.(\d+))?)?$/;

    function localWallToEpoch(year, month, day, hours, minutes, seconds, ms) {
        const wall = NativeDate.UTC(year, month, day, hours, minutes, seconds, ms);
        return isNaN(wall) ? NaN : g.__hostLocalToEpoch(wall);
    }

    function parseLocalDateTime(text) {
        const m = LOCAL_DATE_TIME.exec(text);
        if (!m) return null;
        const ms = m[7] ? Number((m[7] + "00").slice(0, 3)) : 0;
        return localWallToEpoch(+m[1], +m[2] - 1, +m[3], +m[4], +m[5], +(m[6] || 0), ms);
    }

    function PatchedDate(...args) {
        if (!new.target) return NativeDate();
        let constructorArgs = args;
        if (args.length === 1 && typeof args[0] === "string") {
            const local = parseLocalDateTime(args[0]);
            if (local !== null) constructorArgs = [local];
        } else if (args.length >= 2) {
            const [year, month, day = 1, hours = 0, minutes = 0, seconds = 0, ms = 0] = args.map(Number);
            constructorArgs = [localWallToEpoch(year, month, day, hours, minutes, seconds, ms)];
        }
        return Reflect.construct(NativeDate, constructorArgs, new.target);
    }

    PatchedDate.prototype = nativeProto;
    PatchedDate.now = NativeDate.now;
    PatchedDate.UTC = NativeDate.UTC;
    PatchedDate.parse = (text) => {
        const local = typeof text === "string" ? parseLocalDateTime(text) : null;
        return local === null ? NativeDate.parse(text) : local;
    };
    Object.defineProperty(nativeProto, "constructor", { value: PatchedDate, writable: true, configurable: true });

    nativeProto.getTimezoneOffset = function () {
        const t = this.getTime();
        return isNaN(t) ? NaN : g.__hostZoneOffset(t);
    };
    for (const field of ["FullYear", "Month", "Date", "Day", "Hours", "Minutes", "Seconds", "Milliseconds"]) {
        const utcGetter = nativeProto["getUTC" + field];
        nativeProto["get" + field] = function () {
            const t = this.getTime();
            return isNaN(t) ? NaN : utcGetter.call(new NativeDate(t - g.__hostZoneOffset(t) * 60000));
        };
    }

    g.Date = PatchedDate;

    // --- Intl -----------------------------------------------------------------------------------
    // The bundle formats dates with Intl.DateTimeFormat("pl-PL", { timeZone: "Europe/Warsaw", ...})
    // and i18next probes PluralRules/Locale/getCanonicalLocales. Only those Polish numeric shapes
    // are reproduced (matching ICU output); anything else throws a RangeError.

    function isPolish(locales) {
        const first = Array.isArray(locales) ? locales[0] : locales;
        return first === undefined || /^pl([-_]|$)/i.test(String(first));
    }

    function datePattern(o) {
        const fields = [o.year, o.month, o.day];
        if (fields.every((v) => v === undefined)) return null;
        if (o.year !== "numeric" || (o.month !== "numeric" && o.month !== "2-digit") ||
            (o.day !== "numeric" && o.day !== "2-digit")) {
            throw new RangeError("Intl.DateTimeFormat: unsupported date fields " + JSON.stringify(fields));
        }
        // ICU's Polish numeric date always pads the month.
        return (o.day === "2-digit" ? "dd" : "d") + ".MM.yyyy";
    }

    function timePattern(o) {
        const fields = [o.hour, o.minute, o.second];
        if (fields.every((v) => v === undefined)) return null;
        if (o.hour !== "2-digit" || o.minute !== "2-digit" || (o.second !== undefined && o.second !== "2-digit")) {
            throw new RangeError("Intl.DateTimeFormat: unsupported time fields " + JSON.stringify(fields));
        }
        return o.second === undefined ? "HH:mm" : "HH:mm:ss";
    }

    const DATE_TIME_OPTIONS = new Set(["timeZone", "year", "month", "day", "hour", "minute", "second", "hour12", "hourCycle"]);

    class DateTimeFormat {
        constructor(locales, options = {}) {
            if (!isPolish(locales)) throw new RangeError("Intl.DateTimeFormat: only pl-PL is supported");
            for (const key of Object.keys(options)) {
                if (options[key] !== undefined && !DATE_TIME_OPTIONS.has(key)) {
                    throw new RangeError("Intl.DateTimeFormat: unsupported option " + key);
                }
            }
            if (options.hour12 === true || (options.hourCycle !== undefined && options.hourCycle !== "h23")) {
                throw new RangeError("Intl.DateTimeFormat: only the 24-hour clock is supported");
            }
            const date = datePattern(options);
            const time = timePattern(options);
            this._pattern = date && time ? date + ", " + time : date || time || "d.MM.yyyy";
            this._timeZone = options.timeZone === undefined ? "" : String(options.timeZone);
        }

        format(value) {
            const time = value === undefined ? NativeDate.now() : new NativeDate(value).getTime();
            if (isNaN(time)) throw new RangeError("Invalid time value");
            return g.__hostFormatDate(time, this._timeZone, this._pattern);
        }

        resolvedOptions() {
            return { locale: "pl-PL", calendar: "gregory", numberingSystem: "latn", timeZone: this._timeZone };
        }
    }

    const PLURAL_CATEGORIES = { pl: ["one", "few", "many", "other"], en: ["one", "other"] };

    class PluralRules {
        constructor(locales, options = {}) {
            const first = Array.isArray(locales) ? locales[0] : locales;
            this._language = String(first || "en").toLowerCase().split(/[-_]/)[0];
            if (!PLURAL_CATEGORIES[this._language]) throw new RangeError("Intl.PluralRules: unsupported locale " + first);
            this._ordinal = options.type === "ordinal";
        }

        select(value) {
            const n = Number(value);
            if (this._ordinal) return "other";
            const integer = Number.isInteger(n);
            if (this._language === "pl") {
                if (!integer) return "other";
                if (n === 1) return "one";
                const mod10 = n % 10;
                const mod100 = n % 100;
                return mod10 >= 2 && mod10 <= 4 && !(mod100 >= 12 && mod100 <= 14) ? "few" : "many";
            }
            return integer && n === 1 ? "one" : "other";
        }

        resolvedOptions() {
            return { locale: this._language, pluralCategories: PLURAL_CATEGORIES[this._language].slice() };
        }
    }

    class Locale {
        constructor(tag) {
            this.baseName = String(tag);
            this.language = this.baseName.split(/[-_]/)[0];
        }

        toString() {
            return this.baseName;
        }
    }

    const unsupported = (name) =>
        function () {
            throw new RangeError("Intl." + name + " is not supported by the desktop PDF renderer");
        };

    g.Intl = {
        DateTimeFormat,
        PluralRules,
        Locale,
        getCanonicalLocales: (locales) => (locales == null ? [] : [].concat(locales).map(String)),
        NumberFormat: unsupported("NumberFormat"),
        ListFormat: unsupported("ListFormat"),
        RelativeTimeFormat: unsupported("RelativeTimeFormat"),
        Collator: unsupported("Collator"),
    };
})(globalThis);
