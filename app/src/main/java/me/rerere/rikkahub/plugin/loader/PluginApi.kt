package me.rerere.rikkahub.plugin.loader

// Adapted from the reference plugin API. Native bindings are supplied by the per-invocation VM.
internal const val PLUGIN_API = """
var module = { exports: Object.create(null) };
var exports = module.exports;
var console = { log(){}, warn(){}, info(){}, error(){}, debug(){} };
// TextEncoder polyfill - UTF-8 encoding
function TextEncoder() {}
TextEncoder.prototype.encode = function(str) {
    str = str || '';
    var bytes = [];
    for (var i = 0; i < str.length; ) {
        var codePoint = str.codePointAt(i);
        if (codePoint < 0x80) {
            bytes.push(codePoint);
        } else if (codePoint < 0x800) {
            bytes.push(0xC0 | (codePoint >> 6));
            bytes.push(0x80 | (codePoint & 0x3F));
        } else if (codePoint < 0x10000) {
            bytes.push(0xE0 | (codePoint >> 12));
            bytes.push(0x80 | ((codePoint >> 6) & 0x3F));
            bytes.push(0x80 | (codePoint & 0x3F));
        } else {
            bytes.push(0xF0 | (codePoint >> 18));
            bytes.push(0x80 | ((codePoint >> 12) & 0x3F));
            bytes.push(0x80 | ((codePoint >> 6) & 0x3F));
            bytes.push(0x80 | (codePoint & 0x3F));
        }
        i += codePoint > 0xFFFF ? 2 : 1;
    }
    return new Uint8Array(bytes);
};

// TextDecoder polyfill - UTF-8 decoding
function TextDecoder(encoding) {
    this.encoding = encoding || 'utf-8';
    this.fatal = false;
    this.ignoreBOM = false;
}
TextDecoder.prototype.decode = function(input) {
    if (!input) return '';
    var bytes;
    if (input instanceof Uint8Array) {
        bytes = input;
    } else if (input instanceof ArrayBuffer) {
        bytes = new Uint8Array(input);
    } else {
        return '';
    }
    var result = '';
    var i = 0;
    while (i < bytes.length) {
        var byte1 = bytes[i++];
        if (byte1 < 0x80) {
            result += String.fromCodePoint(byte1);
        } else if ((byte1 & 0xE0) === 0xC0) {
            var byte2 = bytes[i++];
            result += String.fromCodePoint(((byte1 & 0x1F) << 6) | (byte2 & 0x3F));
        } else if ((byte1 & 0xF0) === 0xE0) {
            var byte2 = bytes[i++];
            var byte3 = bytes[i++];
            result += String.fromCodePoint(((byte1 & 0x0F) << 12) | ((byte2 & 0x3F) << 6) | (byte3 & 0x3F));
        } else if ((byte1 & 0xF8) === 0xF0) {
            var byte2 = bytes[i++];
            var byte3 = bytes[i++];
            var byte4 = bytes[i++];
            result += String.fromCodePoint(((byte1 & 0x07) << 18) | ((byte2 & 0x3F) << 12) | ((byte3 & 0x3F) << 6) | (byte4 & 0x3F));
        }
    }
    return result;
};

// btoa polyfill
var btoa = function(str) {
    var chars = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/';
    var result = '';
    for (var i = 0; i < str.length; i += 3) {
        var b1 = str.charCodeAt(i);
        var b2 = (i + 1 < str.length) ? str.charCodeAt(i + 1) : 0;
        var b3 = (i + 2 < str.length) ? str.charCodeAt(i + 2) : 0;
        result += chars[(b1 >> 2) & 0x3F];
        result += chars[((b1 << 4) | (b2 >> 4)) & 0x3F];
        result += (i + 1 < str.length) ? chars[((b2 << 2) | (b3 >> 6)) & 0x3F] : '=';
        result += (i + 2 < str.length) ? chars[b3 & 0x3F] : '=';
    }
    return result;
};

// atob polyfill
var atob = function(str) {
    str = str.replace(/\s/g, '');
    var chars = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/';
    var result = '';
    for (var i = 0; i < str.length; i += 4) {
        var c1 = chars.indexOf(str[i]);
        var c2 = chars.indexOf(str[i + 1]);
        var c3 = chars.indexOf(str[i + 2]);
        var c4 = chars.indexOf(str[i + 3]);
        result += String.fromCharCode((c1 << 2) | (c2 >> 4));
        if (c3 !== -1) result += String.fromCharCode(((c2 << 4) | (c3 >> 2)) & 0xFF);
        if (c4 !== -1) result += String.fromCharCode(((c3 << 6) | c4) & 0xFF);
    }
    return result;
};

// dataStore 桥接对象 - 插件可直接调用
var dataStore = {
    set: function(key, value) {
        if (!__dataStoreBridge) throw new Error('dataStore bridge not available');
        var r = JSON.parse(__dataStoreBridge('set', JSON.stringify({key: key, value: value})));
        if (!r.success) throw new Error(r.error || 'dataStore.set failed: ' + key);
        return true;
    },
    get: function(key) {
        if (!__dataStoreBridge) return null;
        var r = JSON.parse(__dataStoreBridge('get', JSON.stringify({key: key})));
        if (!r.success) return null;
        return r.value;
    },
    del: function(key) {
        if (!__dataStoreBridge) return false;
        var r = JSON.parse(__dataStoreBridge('delete', JSON.stringify({key: key})));
        return r.success === true;
    },
    list: function(prefix) {
        if (!__dataStoreBridge) return [];
        var r = JSON.parse(__dataStoreBridge('list', JSON.stringify({prefix: prefix || ''})));
        if (!r.success) return [];
        return r.keys || [];
    }
};

// fetch 同步包装
function fetch(url, options) {
    if (!__nativeFetch) {
        throw new Error('fetch is not available: native fetch not injected');
    }
    var optsJson = options ? JSON.stringify(options) : '{}';
    var resultJson = __nativeFetch(url, optsJson);
    var result = JSON.parse(resultJson);
    if (!result.success) {
        throw new Error(result.error || 'fetch failed');
    }
    return {
        ok: result.ok,
        status: result.status,
        headers: result.headers,
        body: result.body,
        text: function() { return result.body; },
        json: function() { return JSON.parse(result.body); }
    };
}

// ---------------------------------------------------------------------------
function __httpCall(method, url, options) {
    if (!__httpBridge) throw new Error('http is not available: native bridge not injected');
    options = options || {};
    var payload = {
        method: method,
        url: url,
        headers: options.headers || {},
        body: options.body === undefined || options.body === null ? null : String(options.body),
        contentType: options.contentType || null,
        timeoutMs: options.timeoutMs || 0
    };
    var result = JSON.parse(__httpBridge('request', JSON.stringify(payload)));
    if (!result.success) throw new Error(result.error || 'http request failed');

    var bytesCache = null;
    return {
        ok: result.ok,
        status: result.status,
        url: result.url,
        redirected: result.redirected,
        headers: result.headers,
        body: result.body,
        text: function() { return result.body; },
        json: function() { return JSON.parse(result.body); },
        bytes: function() {
            if (bytesCache) return bytesCache;
            var bin = atob(result.base64 || '');
            var out = new Uint8Array(bin.length);
            for (var i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i) & 0xFF;
            bytesCache = out;
            return out;
        },
        base64: function() { return result.base64 || ''; }
    };
}

function __formEncode(data) {
    var parts = [];
    for (var k in data) {
        if (!Object.prototype.hasOwnProperty.call(data, k)) continue;
        if (data[k] === undefined || data[k] === null) continue;
        parts.push(encodeURIComponent(k) + '=' + encodeURIComponent(String(data[k])));
    }
    return parts.join('&');
}

var http = {
    request: function(method, url, options) { return __httpCall(method, url, options); },
    get: function(url, options) { return __httpCall('GET', url, options); },
    post: function(url, body, options) {
        options = options || {};
        options.body = body;
        return __httpCall('POST', url, options);
    },
    put: function(url, body, options) {
        options = options || {};
        options.body = body;
        return __httpCall('PUT', url, options);
    },
    delete: function(url, options) { return __httpCall('DELETE', url, options); },
    head: function(url, options) { return __httpCall('HEAD', url, options); },
    postForm: function(url, data, options) {
        options = options || {};
        options.body = __formEncode(data);
        options.contentType = options.contentType || 'application/x-www-form-urlencoded; charset=utf-8';
        return __httpCall('POST', url, options);
    },
    postJson: function(url, data, options) {
        options = options || {};
        options.body = typeof data === 'string' ? data : JSON.stringify(data);
        options.contentType = options.contentType || 'application/json; charset=utf-8';
        return __httpCall('POST', url, options);
    },
};
"""
