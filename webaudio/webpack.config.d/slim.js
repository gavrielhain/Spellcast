// The sound program draws nothing and has no calendar: these libraries of the game stay out of it.
config.resolve = config.resolve || {};
config.resolve.alias = Object.assign({}, config.resolve.alias, { './skiko.mjs': false, '@js-joda/core': false });
config.target = 'webworker';
