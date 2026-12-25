package com.spellcast.duel.diag

import com.spellcast.duel.Lang

/**
 * Texts of the profile extras, kept encoded (not as readable resources) and decoded when shown.
 * Each entry is English then Hebrew.
 */
object Lx {
    const val CODE_LABEL = 0
    const val CODE_CHECK = 1
    const val CODE_WRONG = 2
    const val CODE_LOCKED = 3
    const val CODE_OK = 4
    const val PANEL_TITLE = 5
    const val ALL_OFF = 6
    const val CLOSE = 7
    const val CLOSE_SUB = 8
    const val ACTIVE_HINT = 9
    const val SEC_PLAYER = 10
    const val SEC_SOLO = 11
    const val SEC_MORE = 12
    const val SHARED = 13
    const val T_OPEN = 14
    const val T_OPEN_SUB = 15
    const val T_NOHP = 16
    const val T_MANA = 17
    const val T_DMG = 18
    const val T_CD = 19
    const val T_OVERLAY = 20
    const val T_OVERLAY_SUB = 21
    const val T_SPEED = 22
    const val T_PHOTO = 23
    const val T_PHOTO_SUB = 24
    const val T_DUMMY = 25
    const val T_DUMMY_SUB = 26
    const val T_LOWEND = 27
    const val T_LOWEND_SUB = 28
    const val T_WAVE = 29
    const val T_WAVE_SUB = 30
    const val T_DAY = 31
    const val P_BOSS = 32
    const val P_STATS = 33
    const val P_FX = 34
    const val P_SAVES = 35
    const val P_LOG = 36
    const val P_BAL = 37
    const val PHASE = 38
    const val FIGHT = 39
    const val S_LEVEL = 40
    const val S_XP = 41
    const val S_POINTS = 42
    const val S_COINS = 43
    const val S_UPG = 44
    const val SAVE = 45
    const val SAVED = 46
    const val B_NOW = 47
    const val B_COPY = 48
    const val B_PASTE = 49
    const val B_RESTORE = 50
    const val B_DELETE = 51
    const val B_RESET = 52
    const val B_RESET_SURE = 53
    const val B_DONE = 54
    const val B_BAD = 55
    const val B_NONE = 56
    const val L_COPY = 57
    const val L_CLEAR = 58
    const val L_EMPTY = 59
    const val COPIED = 60
    const val BAL_RUN = 61
    const val BAL_SUB = 62
    const val BAL_ROW = 63
    const val BAL_RUNNING = 64
    const val FX_SPELLS = 65
    const val FX_COMBOS = 66
    const val FX_TRIPLES = 67
    const val FX_BOSS = 68
    const val FX_SOUNDS = 69
    const val FX_ATTACK = 70
    const val FX_SPECIAL = 71
    const val FX_TARGET = 72
    const val SPAWN = 73
    const val DAYS = 74
    const val P_EDITOR = 75
    const val E_MESSAGES = 76
    const val E_EVENTS = 77
    const val E_GIFTS = 78
    const val E_BALANCE = 79
    const val E_WEEKLY = 80
    const val E_OTHER = 81
    const val E_ADD = 82
    const val E_REMOVE = 83
    const val E_ID = 84
    const val E_TITLE_HE = 85
    const val E_TITLE_EN = 86
    const val E_TEXT_HE = 87
    const val E_TEXT_EN = 88
    const val E_START = 89
    const val E_END = 90
    const val E_SALE = 91
    const val E_CODE = 92
    const val E_SKIN = 93
    const val E_NONE = 94
    const val E_EXPIRES = 95
    const val E_HASHED = 96
    const val E_MINVER = 97
    const val E_COPY = 98
    const val E_OPEN = 99
    const val E_PREVIEW = 100
    const val E_HOWTO = 101
    const val E_INVALID = 102
    const val E_RELOAD = 103
    const val E_CODE_SHORT = 104
    const val E_BOSS = 105
    const val E_TYPE = 106
    const val E_STYLE = 107
    const val E_DIFF = 108
    const val E_COPIED_CODE = 109
    const val E_OK = 110
    const val R_FIRE_FAIL = 111
    const val H_TITLE = 112
    const val H_LOCK = 113
    const val H_FIRE = 114
    const val H_HP = 115
    const val H_NOCOMBO = 116
    const val H_TIME = 117
    const val H_TIME_OFF = 118
    const val H_ARENA = 119
    const val H_KICK = 120
    const val H_LOCKED = 121
    const val H_RULES = 122
    const val H_NOTE = 123
    const val G_HAT = 124
    const val G_ROBE = 125
    const val G_STAFF = 126
    const val G_SET = 127
    const val G_UNLOCK = 128
    const val P_NEWS = 129
    const val N_VERSION = 130
    const val N_NEW = 131
    const val N_BETTER = 132
    const val N_FIX = 133
    const val N_LINE_HE = 134
    const val N_LINE_EN = 135
    const val N_ADD = 136
    const val N_COPY = 137
    const val N_TO_CFG = 138
    const val N_ADDED = 139
    const val N_HOWTO = 140
    const val N_HEADER = 141
    const val N_MSG_TITLE = 142
    const val N_CLEAR = 143
    const val N_EMPTY = 144
    const val G_HERO = 145
    const val G_HERO_STORY = 146
    const val TAB_PLAYER = 147
    const val TAB_CREATE = 148
    const val TAB_PLAY = 149
    const val TAB_LAB = 150
    const val TAB_LIVE = 151
    const val TAB_DATA = 152
    const val C_PREVIEW = 153
    const val C_PREVIEW_SUB = 154
    const val C_PUBLISH = 155
    const val C_RESET = 156
    const val C_BOSSES = 157
    const val C_SPELLS = 158
    const val C_ARENAS = 159
    const val C_LOOKS = 160
    const val C_ACH = 161
    const val C_SCHED = 162
    const val C_THEMES = 163
    const val C_FLAGS = 164
    const val C_MAINT = 165
    const val F_NAME_HE = 166
    const val F_NAME_EN = 167
    const val F_BASE = 168
    const val F_HUE = 169
    const val F_HP = 170
    const val F_DMG = 171
    const val F_SPEED = 172
    const val F_MANA = 173
    const val F_CD = 174
    const val F_TRY = 175
    const val F_SAVE = 176
    const val F_SAVED = 177
    const val F_NEW = 178
    const val F_TINT = 179
    const val F_AMOUNT = 180
    const val F_FOG = 181
    const val F_WEATHER = 182
    const val F_ROBE = 183
    const val F_GLOW = 184
    const val F_STAT = 185
    const val F_TARGET = 186
    const val F_SEASON = 187
    const val F_DATE = 188
    const val F_BANNERS = 189
    const val F_NOTHING = 190
    const val F_BLOCK_ONLINE = 191
    const val F_TO_BALANCE = 192
    const val F_CLEAR = 193
    const val F_TUNE_NOTE = 194
    const val F_INVALID = 195
    const val F_ON = 196
    const val F_OFF = 197
    const val F_TIMELINE = 198
    const val F_NOW = 199
    const val P_SANDBOX = 200
    const val P_AIVAI = 201
    const val P_BVB = 202
    const val P_REPLAY = 203
    const val P_TUNER = 204
    const val P_DIRECTOR = 205
    const val P_FOE = 206
    const val P_START = 207
    const val P_WIZARD = 208
    const val P_STILL = 209
    const val P_SIM = 210
    const val P_WINS = 211
    const val P_AVG = 212
    const val P_NO_REPLAY = 213
    const val P_WATCH = 214
    const val P_RECORDED = 215
    const val P_AUTO = 216
    const val P_SLOWMO = 217
    const val P_HIDE_HUD = 218
    const val P_LEVEL = 219
    const val P_SIDE_A = 220
    const val P_SIDE_B = 221
    const val P_RECORD = 222
    const val P_RUNNING = 223
    const val X_SOUND = 224
    const val X_PARTICLE = 225
    const val X_NET = 226
    const val X_PERF = 227
    const val X_PITCH = 228
    const val X_VOLUME = 229
    const val X_KIND = 230
    const val X_COUNT = 231
    const val X_SIZE = 232
    const val X_GRAVITY = 233
    const val X_TAP = 234
    const val X_DELAY = 235
    const val X_JITTER = 236
    const val X_LOSS = 237
    const val X_NET_NOTE = 238
    const val X_RUN = 239
    const val X_RESULT = 240
    const val X_LAST = 241
    const val X_FRAMES = 242
    const val X_SPEED = 243
    const val X_MUSIC = 244
    const val X_STOP = 245
    const val V_EVENTS = 246
    const val V_TIME = 247
    const val V_GIFT = 248
    const val V_NOTE = 249
    const val V_METEORS = 250
    const val V_DOUBLE = 251
    const val V_MANA = 252
    const val V_HEAL = 253
    const val V_PAUSE = 254
    const val V_RESUME = 255
    const val V_SLOW = 256
    const val V_SEND = 257
    const val V_SENT = 258
    const val V_NOBODY = 259
    const val V_NOT_IN = 260
    const val D_DASH = 261
    const val D_CODES = 262
    const val D_EXPORT = 263
    const val D_HOW_MANY = 264
    const val D_PREFIX = 265
    const val D_MAKE = 266
    const val D_MADE = 267
    const val D_EXPORT_BTN = 268
    const val D_IMPORT_BTN = 269
    const val D_IMPORTED = 270
    const val D_BAD = 271
    const val D_SPELLS = 272
    const val D_RESULTS = 273
    const val D_STARS = 274
    const val D_COMBOS = 275
    const val D_ACCURACY = 276
    const val D_WHAT = 277
    const val D_TOOLS = 278
    const val D_DRAFT = 279
    const val D_BENCH = 280
    const val M_TITLE = 281
    const val M_AMOUNTS = 282
    const val M_ADD_LEVELS = 283
    const val M_TO_LEVEL = 284
    const val M_ITEMS = 285
    const val M_ALL_SKINS = 286
    const val M_ALL_SPELLS = 287
    const val M_EVERYTHING = 288
    const val M_CLEAR = 289
    const val M_GALLERY = 290
    const val M_CHOSEN = 291
    const val M_SEARCH = 292
    const val M_ALL = 293
    const val M_ONLY_CHOSEN = 294
    const val M_NOT_SOLD = 295
    const val M_CHARACTERS = 296
    const val M_EFFECTS = 297
    const val M_SPELLS = 298
    const val M_UPGRADES = 299
    const val M_CHAPTERS = 300
    const val M_BOSSES = 301
    const val M_MODES = 302
    const val M_TITLES = 303
    const val M_UP_LEVELS = 304
    const val M_PICK_SHOWN = 305
    const val M_DROP_SHOWN = 306
    const val M_DONE = 307
    const val M_OPTIONS = 308
    const val M_MESSAGE = 309
    const val M_PLAYER = 310
    const val M_DAYS = 311
    const val M_UNTIL = 312
    const val M_NO_END = 313
    const val M_KIND = 314
    const val M_INSTANT = 315
    const val M_SHORT = 316
    const val M_INSTANT_SUB = 317
    const val M_SHORT_SUB = 318
    const val M_WORD = 319
    const val M_PREVIEW = 320
    const val M_CREATE = 321
    const val M_EMPTY = 322
    const val M_KEY = 323
    const val M_SIGNING = 324
    const val M_READY = 325
    const val M_SHARE = 326
    const val M_SHARE_QR = 327
    const val M_COPY = 328
    const val M_NEW = 329
    const val M_HISTORY = 330
    const val M_NO_HISTORY = 331
    const val M_DUPLICATE = 332
    const val M_SHOW = 333
    const val M_TEMPLATES = 334
    const val M_TEMPLATE_NAME = 335
    const val M_TEMPLATE_SAVE = 336
    const val M_NEED_NET = 337
    const val M_FULL = 338
    const val M_BAD_WORD = 339
    const val M_STEPS = 340
    const val M_COPY_FILE = 341
    const val M_OPEN_SITE = 342
    const val M_AND_MORE = 343
    const val M_FOR = 344
    const val M_NO_SHARE = 345

    private val D = arrayOf(
        "MlhHPw==", "ppD0z6ey",
        "NFlXPwI=", "pqz0+qe4upib/w==",
        "JkVMNBcBDlYoDhwEAgpRJQIXTz8WVVcZaVoWVw==", "ppD0z6eyTe7lvKDzw6+hblHgg43p9szu1byn8/avrZfbF/Tzp4G6rJvB5YyB7QJgVAYHKQ==",
        "JVhMeh1AA0BsH0BNMwsWYCVfRnoWSAhVKEtdVDMWS2AQUEIzHgEEV2xOAwAlWFUpHw==", "pq70z6eLupFsvKzzxa+hYKaX9MOngLqgm/7lhIHt7+pfF/TOp4i6qpv/EvPPr6GX1eCJjecBupCb/uW1dq+pl9Pgto3jAUgIaBgS88Wvn5fC",
        "PkdGNBVFQxkABF1Pdh5XMlFDSz9QQh9WOwUSTThYTCgUF047GU9NVCkFRw==", "ppf0/qeLuq5iS+WwgePv6qafA43u9vru17ymBIHp7+qmk/Typ7i6oWy8pvP+r6iX2OC6",
        "MFNOMx4BAFwiHg==", "pp30/qeJuqCb8xLz9q+hl+Xgto3s",
        "JUJRNFBEG1w+EkZMPxZfYB5RRQ==", "pqz0y6e1Te7YvKnzyg==",
        "M1ZAMVBVAhktS1xLJBVZLFFHTzsJRB8=", "pqD0zKeJuq1svK7z/6+vl9bgvHqnibqrm/LluA==",
        "OV5HPwMBGVEpS1FWOQ9WYBBZR3oESQRKbAZXSiNYVy5RQ0szAwEdUSMFVx92DFAlUVRMPhUBAkkpBUEEIhBdLVFWRDsZTw==", "pqn0+6eLuqCbwxLzxq+SYKaj9MGni7qRbLyn88avkmCmo/Twp4W6kZvy5bx2r6mX6eC/jdT2+O7TS+Wwge7v1EoX9M6nhrqsm/gS8/KvrZfb4LR6p7G6rJvB5bl2r5GX5OCy",
        "JVhMNgMBAld2SxcVcgs=", "pqz0xqe4uqRsvJbz9K+hl+3guo3tG00cfU9B",
        "IVtCIxVTTU0jBF5X", "pqz0xqe4Te7lvKXz8a+n",
        "Il5NPRxETUkgCktBJFhXLh1O", "pqn086e2up5svKvzwa+hl+IX9Munvbqom/g=",
        "PFhRP1BVAlYgGA==", "pqz0xqe4uqRsvJLzw6+Zl9Xguo3t",
        "MFtQNVBIAxkrCl9BJVhPKQVfAzwCSAhXKBg=", "ppP0+Ke4uqVsvKDzy1jv0aap9POntrqebLyQ88tY79empvTyp7i6pA==",
        "JFlPNRNKTVw6DkBdIhBRLhY=", "ppP08Ke4uq6bwRLzwq+jl+0=",
        "MBdVMxVWTVYiB0sedgxQJVFFRjscAR5YOg4STSVYUyUBQwM7HkVNWiMGV1d2GlkjGhdUMhVPTU0kAkEEPwsYLxdR", "pp30/Ke0uqub/xLzx6+kl+DgsGBQ9vnu5bys88+vkJflF/TOp7G6p5vy5Y6B4e/qUeCDjdn28+7kvJgEge3v16ai9MynibqTbLyp8/+vrJfv4ImN4gG6opv65bGB4Q==",
        "OFlVMx5CBFsgDg==", "pqD0+6e4upmb/uWOdq+ml+3gs43k",
        "NFlHNhVSHhkhClxF", "pqn0yqeBuq1svKLzz6+Yl9Dgto3U9vTu5g==",
        "NVZOOxdETVQ5B0ZNJhRRJQM=", "pqn0waeFuqCb9xLz9q+ul9Y=",
        "Il9MKAREHxkvBF1IMhdPLgI=", "ppD0w6eHuqybwxLzwK+ml9Hgunqnubqbm/LlhIHs",
        "NVJBLxcBAk8pGV5FLw==", "pp70waewupNsvJLzz6+cl+TgunqnsLqpm/nlvYHl",
        "N0VCNxUBH1g4Dh4EPhFMIh5PRilcAQ9WPxgSVyIZTCVRVk0+UFEFWD8OHgQ5CEgvH1JNLlBFCFolGFtLOAsUYB9SVy0fUwY=", "ppD0/KewTe7ovJrzz6+hl+/guo3tDU3u3Lyk88OvkJfoF/T+p7O6oJvJ5bB6WO/eppH0y1D2+O7lvK7zx1jv1Kam9M+ngEEZm//ls4Hk79imovTwUPb57tW8mvPPr6lgpqL08qeIupM=",
        "NlZOP1BSHVwpDw==", "pqn0zqe4upGb/uWOdq+sl+/gio3n9so=",
        "IV9MLh8BAFYoDg==", "pqn0/KewTe7qvKvzyq+tl+w=",
        "P1gDOAVVGVYiGBJLOFhLIwNSRjRLAQRXbB9aQXYeUScZQwO4/5lNXz4OV14zCxg0GVIDOxNVBFYi", "pqb0xqe4Te7XvJbz/K+tl9nguo3tAbqbm/cS88KvppfQ4LlhUPb87uu8mvPHWNrPyRf0xKeGup2b8uW0dq+ol9sX9M6nhbqbm/7luIHs",
        "JUVCMx5IA15sD0dJOwE=", "pqb0z6ewupNsvKLzz6+ml+TgvA==",
        "M1hQKRVSTVgiDxJLJghXLhRZVylQUhlYIg8SVyIRVCw=", "pqb0z6eAuqCb9hLzw6+hl9nguo3h9vTu0UvlhoHt796mpPTDp7xN7t28rPPxr62X7A==",
        "JlJCMVBRBVYiDhJXPxVNLBBDSjUe", "pqP0yae/uqCb8uWOdq+gl+3gh43l9vIZm/zluIHR",
        "MFVMLwQBXwtsDUBFOx1LYBAXUD8TTgNdbApcQHYUVzdRUFE7AEkEWj8=", "pqb0+KeJuqNsWQAEgdzv6Kau9MOnv7qgm/YS88evkZfR4LqN6fb5GZv+5baB0O/kpq70/ae1Te7svKzzw6+jl+U=",
        "IkJRLBlXDFVsGEZFJAxLYBBDAy0RVwg=", "pqP0zqe4upCbw+W3ge3v6lHgvY3a9vru1byu88JY79GmpfTG",
        "OFkDLhhETV8lDFpQeljI3+CJAzsURR4ZLQVLBDUKXSEFQlE/", "pqb0/aeJuqhgS8K7x8YYl+/gto3R9vTu70vlv4HkGJfo4IWN5fbF",
        "NVZXP1BOCxk4A1cEMhlRLAgXQDIRTQFcIgxXBDcWXGAUQUY0BFI=", "pqP08KexupGb8uW+dq+Rl+0X9M6nsbqTm/nljHavrJfo4LaN7vb0GZv+5bCB6O/Zpp/0z6eDuqCb9g==",
        "O0JOKlBVAhktS1BLJQs=", "ppD0/qe4up+b/xLzyq+pl+Tggg==",
        "NFNKLlBSGVg4GA==", "ppX08qe4uqKbwRLz9q+Sl+Tgg43p9vA=",
        "NFFFPxNVHhk4DkFQMwo=", "pqb0z6eyup5svKLz8q+fl+nguo3t",
        "IlZVP1BDDFonHkJX", "pqX0w6ewuqyb8hLz/6+ml+jgi43k",
        "NEVRNQIBAVYr", "pq70z6e/uqZsvJvzxK+hl+Hgto3a",
        "M1ZPOx5CCBk+DkFROgxL", "pp30z6eHuqmb/uWOdq+ol+jgtY3l9vI=",
        "IV9CKRU=", "pp70xqew",
        "N15EMgQ=", "pqv0/aeJuqg=",
        "PVJVPxw=", "pp/0xKe1",
        "PVJVPxwBHVYlBUZXdlBgEFg=", "ppf0/ae0uqqb/uWOdq+Yl+jggo3p9vju0w==",
        "PFZEMxMBHVYlBUZX", "ppf0/ae0uqqb/uWOdq+fl9Dgvg==",
        "NlhPPlBCAlAiGA==", "pqn0wqewupub/uWOdq+ul+Xgsg==",
        "IkdGNhwBGEkrGVNAMws=", "pp70yaeJuqyb+eW9dq+kl+bgio3p9vA=",
        "IlZVPw==", "pp70xKe4upGb/w==",
        "IlZVPxQ=", "ppf086e/upE=",
        "M1ZAMVBUHRkiBEU=", "pqX0w6ewuqyb8hLz9K+jl9jguo3l",
        "MlhTI1BVBVxsGFNSMw==", "pqP0+KeLup6bwRLzwq+Rl+/guo3Y9vk=",
        "I1JQLh9TCBkqGV1JdgxQJVFUTzMAQwJYPg8=", "pp70zae3uqybwxLzyK+sl+3gto3n",
        "I1JQLh9TCA==", "pp70zae3uqybww==",
        "NVJPPwRE", "pqn0zae4up6b/w==",
        "I1JQPwQBGVEpS0FFIB0=", "pqf0w6eFuqybyhLzwq+Rl+/guo3Y9vk=",
        "JVZTehFGDFAiS0ZLdh1KIQJSAz8GRB9AOANbSjFYECFRVUI5G1QdGSUYEkk3HF1gF15RKQQI", "pqv0zae4up+b/xLz9q+tl9Dgh43aAbqnm/7ls4Hf7+pR4LeN6/bxGWS8oPPPr6mX5OC6eqeBupCb9eWMdq+fl+TgsI3tCA==",
        "NVhNPw==", "pqb0z6eHups=",
        "JV9KKVBIHhkiBEYEN1hLIQdSAzgRQgZMPA==", "pqH0zlD28e7cS+W2geHv0aai9MNQ9sTu0EvljYHm79mmn/TO",
        "P1gDOBFCBkw8GBJdMww=", "ppX0yae4uqCb9BLzxq+hl+4X9MinuLqom/7lvYHh790=",
        "MlhTI1BNAl4=", "pqP0+KeLup6bwRLzwq+hl+TgvY3v",
        "MltGOwI=", "ppf0w6eGuqyb8g==",
        "P1gDPwJTAks/S0BBNRdKJBRT", "pqv0ylD2ze7kvJvzyK+tYKae9MinuLqpm/7ljg==",
        "MlhTMxVF", "pqP0z6eDupObzA==",
        "I0JNegRJCBk/Al9ROhlMKR5Z", "pqP08qeHupNsvKbz96+hl+/gto3s9svu1bym",
        "MBdQMx1UAVg4DlYEJhRZORRFAzwZRgVNP0tXUjMKQWATWFApUARcHT9LRk07HUs=", "pp70zaeGuqZsvKzzxa+tl+/gt3qngbqlm/zluXavqZfq4L96p7C6rJvKEgFnXEtgppP0+Ke/uqCb9g==",
        "Bl5NKVAEXB0/S/CTdl0KZAIXUA==", "ppf0w6eHuq6b/uWEge3v6lESEn4DAa+ObE4AACVY7+mml/Tp",
        "Il5OLxxAGVAiDBIBZ1xLYB5RA39CBR7bzM0=", "pqn0yae/uq1sTgMAJVjv3qad9M+nu00cfk9Bxtbe",
        "IkdGNhxS", "pqv0zaeIuqCb9g==",
        "MlhOOB9S", "ppD0z6e/uqib/g==",
        "JUVKKhxETVojBlBLJQ==", "ppD0z6e/uqib/hLzyK+Rl+Tgv43Z",
        "M1hQKVBAGU0tCFlX", "pqP08KeGup2b/uWOdq+pl+Tggg==",
        "IlhWNBRS", "ppH0xqe4uqWb8uW5",
        "MENXOxNKTVcjHA==", "pqP08KeGup2b/xLz9K+jl9jguo3l",
        "IkdGORlAARktH0ZFNRMYLh5A", "pqP08KeGup2b/xLzyK+hl+TgtI3j9scZm8nlv4HR79mmog==",
        "JUVCMx5IA15sH1NWMR1M", "pqn0wqeJupNsvKLzz6+ml+TgvA==",
        "MFNHehEBDkspCkZRJB0=", "pqP0z6eAup2bwRLzz6+el+Tgiw==",
        "FVZaKQ==", "pq70xKe4uqQ=",
        "Il9CKBVFTVojBVRNMVhdJBhDTCg=", "ppX0z6eJuqNsvKbzwq+ql+Lgi43l9scZm//luoHR79WmnfT+p7S6kw==",
        "PFJQKRFGCEpsH10ENxRUYAFbQiMVUx4=", "pqP0z6eyupub/uWOdq+kl+rgv3qntbqQm/zlg4HY79mmqg==",
        "NEFGNARS", "pqf0w6eJuqybyeW9geU=",
        "Nl5FLlBCAl0pGA==", "ppD0z6eyuqBsvKzz/K+Yl+U=",
        "M1ZPOx5CCBlkIWFrGFQYLQRbVzMATQRcPhgSFHhP2sDiBg1pWQ==", "pqf0w6e3uqyb9BIMHCt3Dl0X9MSnurqdm/LluIHh791RBw1tkqH+CGJYGw==",
        "JlJGMRxYTVokCl5IMxZfJQ==", "pqf08KezupFsvJvzx6+tl9Pgug==",
        "J1JRKRlOAxktBVYEJRNRLlFYRXoESQgZOw5XTw==", "pqX08qeAuq1svKfz96+fl+jgvHqntbqQm/rlsYHa",
        "MFNH", "pqP0z6eAup2b/w==",
        "I1JONQZE", "pqP0+6eJuq0=",
        "OFMDchxEGU0pGUEENxZcYBVeRDMEUkEZOQVbVSMdEQ==", "pqn0zKe1uq1sQ+W0ge3v6qau9M+ni03u2byT8/KvkJfk4Il2UPb07tW8pfPDr6uX6B4=",
        "JV5XNhUBRXEpCUBBIVE=", "pqz0z6eLupGbwRIMgdrv0aaf9MOni0Q=",
        "JV5XNhUBRXwiDF5NJRAR", "pqz0z6eLupGbwRIMgejv4Kal9ManuLqTZQ==",
        "JVJbLlAJJVwuGVdTfw==", "pq/0/aeAuqFsQ+WGgenv6Kau9PBZ",
        "JVJbLlAJKFcrB1tXPlE=", "pq/0/aeAuqFsQ+W0gdjv0qar9MOni0Q=",
        "IkNCKAQBRQt8WQQJZ0oVckEXTChQE10LekYDFntKCBRADxlqQBpNXCEbRl12RRguHkAK", "pqP08Ke2uqWb/xIMZEgKdlwGEXdCEU3u3LynBGRICnZcBhF3QhE5CHRRAhRtWO/opq70/VAcTe7SvJDzza+Rl+jgtnM=",
        "NFlHelhEAEk4EhIZdhZXYBRZR3M=", "ppb0w6e0uqRsQ+WMgeHv51EKA43h9vHu1UvlhYHt7+NY",
        "IlZPP1BRCEsvDlxQ", "pqf0zae0uq9svKbz9q+vl+U=",
        "MlhHP1BVAhk/A1NWM1gQMwVWWilQTgMZOANbV3YIUC8fUgo=", "pqP0/ae0uqpsvK7z/6+hl9vgto3TAUXu7Lyb88avkGCmn/T9UPb87tS8rvPyr62X7h4=",
        "IlxKNA==", "ppb0/ae4uqY=",
        "P1hNPw==", "pqb0xqe4",
        "J1ZPMxQBGFc4Al4Efh1VMAVOA2dQQAFOLRJBDQ==", "pqb08Ke0up6byBLz9K+rYFngi43p9soZcUvljoHm79mmpAo=",
        "IlZVPxQBDlYoDhIMORZUOVFeVylQSQxKJEtbV3YITSIdXkBz", "ppD0z6eyTe7lvKzzw6+QYFngi43XAbqtm/nlvYHp79WmpgON2fbx7tlL5YCB7e/epqb0w1k=",
        "PF5NMx1UABk6DkBXPxdWYFlVVjMcRU1XOQZQQSRDGDQZXlB6AEkCVylLWkUlWB1xVUQK", "pqX08qeAuq1svKzzz6+Yl+jgvY3s9vTu5ksa88ivmZfV4It6p7C6mZvy5b2B7ANgpqb0wqe9up2b/uW7dq+sl+fgt3pVEElKZQ==",
        "MlhTI1BVBVxsIWFrGA==", "pqP0+KeLup6bwRLzwq6GCiJ4bQ==",
        "PkdGNFBVBVxsDVtIM1hXLlFwSi44VA8=", "ppP08Ke4uq6bwRLzwq+fl+Tgso3VAbqomtV1TSIwTSI=",
        "IUVGLBlEGhkqBEAEJhRZORRFUA==", "pp30/Ke0uqub/xLzyK+fl+Lguo3u9vkZm/fljYHv7+eml/TDp7w=",
        "IkNGKlAQVxkqAl5IdhFWYAVfRnoWTh9UbApcQHYMWTBRFWA1AFhNTSQOEm4FN3ZiXz1wLhVRTQt2S0ZFJlgaDwFSTXoESQgZKgJeQXYXVmA2XlcSBUNPGWQYW0M4HVxgGFkDLh8BGVEpS1NHNRdNLgUeDVAjVQhJbFgIBDkWGDQZVld6AEAKXGwYV0gzG0xgEFtPegRJCBk4DkpQdlBULx9QAyoCRB5KYEtGTDMWGBMUW0Y5BAEMVSBCEkU4HBgkFFtGLhUBBE1iYWFQMwgYdEsXUzsDVQgZOANXBBwrdw5fPXAuFVFNDHZLRkUmWBoDHlpOMwQBDlEtBVVBJVYWblMXQjQUARlRKQUSBhUXVS0YQwM5GEADXikYEAQ3H1kpHxkpCQREHRl6URJUOhlBJQNEAz0VVU1QOEtFTDMWGDQZUgM9EUwIGSMbV0olVBgvAxdUMwRJBFdsWBJMOQ1KM18=", "pp70xqewTQh2S+W6geHv3Kai9MNQ9vnu1Lyn8/KvmWCmovTGp7a6oJvN5bB2r5qX7Rf07qe1upubweWDgdIYl+XhnRAjbiPu+EU48/+vpJfgFxFgUPbx7tu8q/Pwr6xgppX0xlD22e7ovJjzz6+vl9sX9M6nhrqsm/rlgXavqZbPcEouOFQP7vhLGvP0r6VgpqP0zaeIuqib/uW7dq+ml+bgto3h9sUQYmHljYHk79FRBBl6p7C6qpvIEvP/r5iX1eCJjecNTe7tvKvzyK+tl+4X9MGnvU3u2Lyq8/GvmZfpFwuN7Pb67tW8lPPCWO/Qpp/0z6e6uq1svKfzxq+uYKaD9MuntrqRbLym882vpJfFHgON5fbz7tu8q/Pxr6xue+CKjez2/Bl4URLzwq+rl+DghI3aAbqtmtV4dxk2FkqmnvTGp7BNDHZL5biB7+/ZppH0zlD2z+7QS+WQFRdVLRhDAzkYQANeKRgcCnivjGCmovTKp7dN7uW8p/PHWO/ipqsDjcRiAlQhAkYENRBZLhZSUI3ED2fu5byu88dYDnpR4LeN2fb67uu8kvPPr6Vgpq70/aewuqWb/hLzxq+SYKaj9POnuLqZm/7lvXavqZfV4ImN6fb67uZL5bCB5u/ppqD0/VwBuqmb/hLz/K+tl+sXEHqniLqbm/7ljng=",
        "JV9GejpyIndsD11BJRYfNFFFRjsU", "pqP15DpyIndsvK7zxljv4KaQ9PKnsQ==",
        "PVhCPlBVBVxsCEdWJB1WNFFRSjYV", "pq/0+Ke4upmbwRLzwq+fl+Tgso3VAbqtm8vlsYHj79emrg==",
        "MBdANRRETVcpDlZXdhlMYB1SQikEAVkZIA5GUDMKS2AeRQM+GUYETT8=", "ppD0z6eyTe7qvJrzz6+iYKar9P6ntrqsm8ESEHavqJfk4ImN6fb47uZL5bSB7RiX0OCHjdj2+O7m",
        "M1hQKQ==", "pqb0z6eA",
        "JU5TPw==", "ppb0z6ez",
        "IkNaNhU=", "ppb0yKeBuqyb9A==",
        "NV5FPBlCGFU4Eg==", "pp/0xKeLTe7rvKfz/6+h",
        "OVZQMhVFQxkYA1cENRdcJVFDTHoDSQxLKVESAWdcSw==", "ppf0z6eHupFsvKDzz6+pl+TgsnRQ9vnu67yn88VY79ymnvTDp4u6rJvICARzSRwz",
        "I1JCPgMBGlwgBwgEc0kcM1FaRikDQApcP0cSAWRcS2AUQUY0BFJBGWlYFld2G1ckFEQ=", "ppf0/aeJuqlsvKbzz6+gl+ANA39BBR4Zm//lsYHr7+KmovTwXAFIC2gYEvPGr6GX2eC2jdL29O7RRxIBZVxLYKaQ9M+nsrqgm/Y=",
        "PllPI1BHBEspS0FUMxRUM1FeTXoESQRKbBldSzs=", "pqb0zaeyupFsvKbzwK+sYKaf9P1Q9vbu5byW889Y79Cmng==",
        "I1hMN1BVAlYgGA==", "pqz0xqe4Te7bvKHz/g==",
        "PVhAMVBVBVxsGV1LOw==", "ppf0+Ke4uqWbwRLzwq+vl+Lgiw==",
        "PllPI1BHBEspS0FUMxRUMw==", "pp/0/VD29u7lvJbzz1jv0Kae",
        "NVhWOBxETXEc", "pqD0w6e4uqRsvKnz8q+tl+3guo3t",
        "P1gDOR9MD1Y/", "pqb0xqe4Te7rvKfzyK+pl+Q=",
        "JV5OP1BNBFQlHw==", "pqP0yKewuqWbwRLzwK+ml+4=",
        "P1hNPw==", "pqv0xqex",
        "I1ZNPh9MTVg+DlxF", "pqH0w6eJuq1svKLz8a+Ql+Hguo3a",
        "I1JONQZETV8+BF8EIhBdYANYTDc=", "pqP0z6eHuqmb/xLzyK+sl+bgsI3Y",
        "gai3yFB1BVxsGV1LO1hRM1FbTDkbRAk=", "gai3yFD2+e7bvKHz/ljv4KaV9M+nvQ==",
        "I1hMN1BTGFUpGAgEc0kcMw==", "pqD0z6eGuqBsvKbzwa+rl9kNA39BBR4=",
        "N15EMgQBH0wgDkEENwhILAgXRSgfTE1NJA4SSjMATGATVlcuHEQ=", "pqD0z6eGuqBsvKbz8a+Ql+AX9M2nvbqgm/YS88ivrJfW4IuN4QG6rZv65bQ=",
        "MkVMLR4BAl9sH1pBdipdIR1a", "pqz08KeJTe7YvKzzyK+kl+rgtw==",
        "NlhPPhVPTWsjCVc=", "pqX0xqe4uqebwRLzwq+ul+Xgsg==",
        "PVJEPx5FDEs1S2FQNx5e", "pqP0xKe5uq1svKbzxq+ql+Lgug==",
        "I1JCNh0=", "pqn0xKe9uqKb/w==",
        "MBdQKhVCBFggS1tQMxU=", "ppP08qe4uqFsvKzzz6+tl+bgsA==",
        "Jl9CLldSTVcpHBJBMhFMLwM=", "ppX0z6eJuqNsvIbzyK+sYKag9MmniLqN",
        "J1JRKRlOAw==", "pqX08qeAuq0=",
        "P1JU", "pqD0yaeI",
        "OFpTKB9XCF0=", "pp70w6eFuqybww==",
        "N15bPxQ=", "pp30w6eGuqyb9A==",
        "PV5NP1AJJVwuGVdTfw==", "pp70z6eJuq1sQ+WGgenv6Kau9PBZ",
        "PV5NP1AJKFcrB1tXPlE=", "pp70z6eJuq1sQ+W0gdjv0qar9MOni0Q=",
        "MFNHehEBAVAiDg==", "pqP0z6eAup2bwRLz/6+tl9ngtw==",
        "MlhTI1BVBVxsH1dcIg==", "pqP0+KeLup6bwRLzwq+gl9bggo3o",
        "MFNHehFSTVhsBldXJRlfJVFRTChQQAFVbBteRS8dSjM=", "pqP0z6eAup2b/xLzza+sl+TgsI3S9vkZm/flv4HkGJfl4IqN5/bK7uy8q/PL",
        "MFNHPxQBGVZsH1pBdgtQIQNSR3oDRBlNJQVVV3YdXCkFWFFgUFEYWyACQUx2EUxgF0VMN1BVBVw+Dg==", "ppf0z6eAuppsvK7z9K+tl9nguXqntbqtm/nlt4HQ79WmnQON5Pbz7uW8p/P8r5yX5OCJYFD2+e7ovJrz96+tl+wX9MSniLqk",
        "JV9GegREFU1sAkEEJB1ZJAgXVzVQUQxKOA4SRSVYTCgUF0c/A0IfUDwfW0s4WFcmUUNLP1BPCEE4S0dUMhlMJVEfVzIVAQ5WIQZbUHYVXTMCVkQ/WRtNTSQOEkUmCBgzGVhUKVBIGRklBRJQPh0YNQFTQi4VARpQIg9dU3hYcTRRVEI0UEABSiNLVUt2DFdgFEFGKAkBHVUtEldWdhlLYBAXTj8DUgxeKUcSUD4KVzUWXwMuGERNSiQKQEEyWEslBUNKNBdSQw==", "pqP0wqeGupib8xLzyK+tl+rgvHqnvbqtm/jltYHf79RR4LKN2vb07ty8p/P+WO/ppqsDjeT2z+7fvKnzw6+nYKaj9MunsU0Rm//lsYHr7+KmnQON5PfTWiMGX00iURRgpqL0zqe0uqlsvKzzw6+cl+jggXqnsLqum/flsYHnGJfl4IGN4/b27tm8rQSB6e/QppP0xqe4up6bzeW9gewWYKan9P6niLqRbLyg88tY79ymnvTGp7S6rmy8ovPDr5KX5Bf0xqe6uqVsvKbz/6+vl9bgg43p9vAZm/DlsIHt79OmlfTOXAG6qpvD5b52r6yX5eCxjeP2xe7ZvJgEgezv3qae9M+ni7qdm/7ljng=",
        "JEdHOwRETRx9T0E=", "ppX0yae6uqyb9BIBZ1xL",
        "Jl9CLldSTVcpHBJNOFgdcVVE", "pqn0zlD2+u7fvJsEgenv0qaf9PuntU0cfU9B",
        "MltGOwI=", "ppf0w6eGuqyb8g==",
        "P1gDNhlPCEpsEldQ", "ppX0yae4uqCb9BLzxq+hl+4X9POntLqRm/7ljg==",
        "JV9GejdOAV0pBRJrOB0=", "pqP0xKe0uq+b/+W1",
        "PFZHP1BOCxk8HkBBdgtMIQNbSj0YVU1YIg8SSzocGCceW0d2UEgZGT8DW0ozCxgiA15EMgREHxk4A1NKdhlWOVFEUz8cTU1YIg8SSDMZTiUCF0J6BFMMUCBLXUJ2H1QpBUNGKFBWBVw+DkRBJFhRNFFAQjYbUkM=", "ppX086e0uqBsvKzzxq+tl9kX9MGntLqim/rlvYHlGJfk4LWN5Pb8GZvJ5Y6B4e/nXRf0zKe0uq2bwxLzz6+tl9vgi3qnv7qim/cS88qvr5fYF/TPp7+6kJv75b2B0BiX2OC2jeH28Rmby+WCgdjv5qau9MdQ9vzu17yuBIHm7+emovTHXg==",
        "IVtCIxVT", "pp70zaeGuqY=",
        "MkVGOwRE", "pq70/Ke4upGb/w==",
        "M1ZXLhxEHg==", "ppD08qewuqybwQ==",
        "PVZBKQ==", "pqn0+Kewuqqb/uWO",
        "Jl5XMlBHH1ApBVZX", "ppX0x1D2+u7dvJrzz6+l",
        "NVZXOw==", "ppf08Ke0upmb8uW5",
        "Il9MLVBVBVxsD0BFMAwYLx8XVzIZUk1JJARcQQ==", "pqP0/KezupNsvKbzzq+hl+Tgu43kAbqom/PluIHc79WmqAON5Pb77tg=",
        "PllPI1BJCEspUBJBIB1KOVFYVzIVU01JJARcQXYLXSUCF1cyFQEdTC4HW1c+HVxgF15PPw==", "pp/0/VD29u7cvK0fdq+jl+0X9POnsbqRbLym886vpJfV4LaN0Pb07tFL5YyB7e/Qpq70x1D2/e7mS+Wwgd/v1aam9P9Q9sTu6Lyn8/6vmZfs",
        "IUJBNhlSBdvMzQ==", "ppP08qeAuqyb9tCk8A==",
        "IkNCKAQBDF4tAlwEMApXLVFDSz9QURhbIAJBTDMcGCYYW0Y=", "pqP08Ke2uqWb/xLzyK+vl+Lginqnv7qtm8zlsYHp7+VR4IqN1Pb47uS8k/PL",
        "M1hQKVBCH1wtH11W", "pq70z6eHupFsvKPzw6+Zl+jgvg==",
        "IkdGNhwBAVgu", "pqn0+KewuqqbwRLzyq+vl9jguo3t",
        "MEVGNBEBCF0lH11W", "ppX0z6eJuqNsvKTzz6+Ql+TgiQ==",
        "PVhMMVBFCEolDFxBJA==", "pqn0+KeHuqhsvKzz/q+ol+TgiQ==",
        "MFRLMxVXCFQpBUYENQpdIQVYUQ==", "pq70z6eHupFsvKbzz6+Rl+Pguo3t",
        "NEFGNAQBHlokDlZROh1K", "pqv0z6e2Te7cvKvz/q+tl9Pguo3t",
        "IlJCKR9PDFVsH1pBOx1L", "ppX08qe6uqybwRLz9K+tl9HgiY3p9vju5g==",
        "N1JCLgVTCBk/HFtQNRBdMw==", "pqn08KezuqBsvKXzyq+fl+jgvg==",
        "PFZKNAREA1giCFcEOx1LMxBQRg==", "pqP0z6eyupubwRLz/K+vl+fgto3X9vk=",
        "P1ZOP1AJJVwuGVdTfw==", "pp70x1AJupub+uWMgeHv6lg=",
        "P1ZOP1AJKFcrB1tXPlE=", "pp70x1AJuqmby+W2geTv2aadCg==",
        "PFZHP1BHH1Yh", "pqn0y6e0upibyhLz9K+k",
        "MlhPNQIBHlElDUY=", "pqP0zKe3upNsvJTzx6+a",
        "OVJCNgRJ", "pqD0w6e4uqQ=",
        "NVZOOxdE", "ppf0zKeG",
        "IkdGPxQ=", "pqn0zqe4upGb/uWO",
        "PFZNOw==", "pqn0yqeBuq0=",
        "MlhMNhROGlc=", "pqH0xKe+Te7UvJDzz6+Yl+U=",
        "JUVaehlV", "ppf0w6eAuqCb/uW7",
        "IlZVP1BVAhk4A1cEMgpZJgU=", "pp70xKe4upGb/xLzx6+gl+jgto3o9vk=",
        "IlZVPxQBGVZsH1pBdhxKIRdDA7jstQ==", "ppf086e/upFsvKPzzq+hl+Tgu43kAY+l2A==",
        "P1JU", "pqD0yaeI",
        "MlhPNQI=", "ppH0y6eD",
        "IkNRPx5GGVE=", "ppX0z6eHuqeb/w==",
        "N1hE", "ppX08qeFuqU=",
        "JlJCLhhEHw==", "pqn0zKezTe7cvKfzw6+hl9k=",
        "I1hBPw==", "pqX0xqe4uqeb/w==",
        "NltMLQ==", "pqH0z6e1upE=",
        "MlhWNARS", "ppb0z6eFupE=",
        "NlhCNg==", "pq70+Key",
        "IlJCKR9P", "ppX0z6eBuq0=",
        "NVZXPw==", "pp30yqeJuqCb8Q==",
        "JV9Geh1EA0xsBFwEIhBZNFFTQiM=", "pqP08KeFupGb8uW8dq+pl+Hgto3a9vgZm/LlsYHl",
        "P1hXMhlPChkjBRJQPhlMYBVWWg==", "pqf0w6e+Te7XvK7zw6+lYKam9MqntLqTm/4S88+vrZfs",
        "MFtQNVBCAVY/DhJDNxVdM1FASi4YAQJNJA5ABCYQVy4URA==", "pqv0+6ezuqybwxLzxK+lYKap9POntrqem/LluXavmpfsF/TCp726nZv+5YSB4e/dUeCzjef2xe7VvK8=",
        "MFNHegROTU0kDhJXPhlKJRUXQTscQANaKUsaTzMITGAGXlcyGU9NCWJc0KTFSRZzWA==", "pqP0z6eAup2b/xLzyq+ol+jgtY3l9vIZm//luoHR79WmnfT5UAm6qJvz5bGB7e/XUQcNbZKh/ghiWBs=",
        "I1JQPwQBDFUg", "pqf0w6eFuqybyhLzwq+jl+0=",
        "MEdTNhlEHhkjBV5ddhFWYAVfRnoDQANdLgRKBDcWXGAFX0Z6B0AZWiRLQUckHV0uAg==", "ppP0z6eDuqVsvJrz8Vjv0aah9MOnibqTbLym8/avoZfQ4LaN6QG6rJv65bqB2e/bpq4DjeT2y+7ovKvzz6+s",
        "IlhOP1BHBFwgD0EENwpdYBxeUCkZTwoZIxkSSyMMGC8XF1E7HkYI", "pqD0xqeGTe7SvKbz/6+rl+TgiXqntrqYm8PlvYHlGJfh4LZ6p7+6rpv+5YF2r6SX6eC2jeX2+g==",
        "Plk=", "ppP0z6eDuqU=",
        "PlFF", "pqz0y6e0uqA=",
        "MlhOMx5GTUw8", "pqb0/aeJuqyb+g==",
        "PlkDNB9W", "ppP0+Ke4uqVsvJDzza+Rl+jgtg==",
        "IlZNPhJOFRktGVdKNw==", "pqH0w6eJupNsvJLzz6+Zl+Tgug==",
        "MlhOKgVVCEtsHUEENRdVMARDRig=", "pqn0zaeIuqhsvJLzxK+rYKap9M2niLqo",
        "M1hQKVBXHhkuBEFX", "pqb0z6eATe7svKDzxVjv0aai9Ps=",
        "I1JTNhFYHg==", "pqP0w6e9uqyb8OW9geUYl+bgto3m9sXu1byv",
        "PV5VP1BVGFcpGQ==", "pqz0w6e0uqyby+WxgecYl+bgug==",
        "NV5RPxNVAks=", "pqb0xKexuqA=",
        "PkdTNR5EA00=", "pq708qe4uqg=",
        "IkNCKAQ=", "pqP08Ke2uqWb/w==",
        "Jl5ZOwJFTREvBF9UIwxdMlg=", "ppD0z6eAuqRsQ+W6ge/v6aamCg==",
        "PkdTNR5EA01sGEZFOBxLYAJDSjYc", "pqP0w6eJuqCb+hLz9K+tl+/gsHqnsLqnm8zlsYHl",
        "IEJKORsBH1w/Hl5QdlAdcVVEAzwZRgVNP0I=", "pp30z6eHuqmb/xLzyK+sl+jgi43kAUUcfU9BBIHf7+impvTPp4tE",
        "Jl5NKVBOCxlpWhZXbFgdclVEAzUWAUgKaBg=", "ppf0w6eHuq6b/uWEge3v6lHgio3sAUgIaBgIBHNKHDNR4L2N2vb47tZLFxdyCw==",
        "MEFGKBFGCBkgDlxDIhACYFQGBylQUg==", "pqf0z6eJuqNsvKzzyK+tl9fggWBQBFwdP0vljYHY7/M=",
        "P1gDPBlGBU1sGVdHOQpcJRUXWj8EG01YKh9XVnYZGCYYUEsuUEgZGTsKW1AlWFAlA1I=", "ppX0z6eyTe7QvKIEgezv1aaQ9ManuU3u67ya88dCGJfh4LSN2Pb0GZvM5YyB6RiX5eC2jeABuqeb/OW/gewYl+rgs43v",
        "JlZXORg=", "ppH0/qe4uqCb/w==",
        "MlZQLgMbTRx9T0EElM8YMxRUTDQUUlcZaVkWVw==", "pqP0wqe9uqybwQgEc0kcM1H1lHqniLqZm/LlsYHSAmBUBQcp",
        "MEJXNVBCDFQpGVM=", "pqn0/Ke9uqeb/xLzxq+tl+ngto3u9vXu1byY",
        "IltMLVBMAk0lBFwEORYYIhhQAzIZVR4=", "pqP0w6e9uqyb8RLzxq+hl+ngunqnsLqnm/DlsYHSGJfj4LCN5fbx7tm8mA==",
        "OV5HP1BVBVxsCVNWJQ==", "pqP0+6eLupGbwRLzwq+cl9Dguo3t",
        "PVJVPxw=", "pp/0xKe1",
        "M1hXLh9M", "pqv0xKe5uq0=",
        "JVhT", "pqv0xKeDuqWb/w==",
        "I1JANQJFTVQ1S1RNMRBMMw==", "pqP0/ae9uqGbwRLzwq+fl9ngso3l9scZm8LluIHh",
        "I0JNNBlPCtvMzQ==", "pp/0/5Khyw==",
        "IlhWNBQBAVgu", "pqn0+KewuqqbwRLz8K+kl+jgv43p9vA=",
        "IVZRLhlCAVxsB1NG", "pqn0+KewuqqbwRLzwa+kl9bguo3X9vTu0Q==",
        "P1JXLR9TBhkgClA=", "pqn0+KewuqqbwRLz/q+Rl9s=",
        "IVJRPB9TAFgiCFcEJgpXJhhbRig=", "pqn0yVD2/O7VvJTzw6+al+jgvg==",
        "IV5XORg=", "pqX0z6ewuq1svJTzyq+hl+0=",
        "J1hPLx1E", "ppX0z6eHuqeb/w==",
        "Ol5NPg==", "ppb0z6ez",
        "MlhWNAQ=", "pqz0xKe0upM=",
        "Il5ZPw==", "pqX0z6eyuqU=",
        "NkVCLBlVFA==", "pqz0y6e4uqqb/w==",
        "JVZTegROTVs5GUFQ", "ppf0yKe4upub/xLzyq+cl+jghY3l9sg=",
        "NVJPOwkBRVQ/Qg==", "pqP086e1uqCb/xIMgebv9KaeCg==",
        "O15XLhVTTREhGBs=", "pp/0+KeyTRGb9eWQgdER",
        "PVhQLlBMCEo/ClVBJVgQZVg=", "pqP0z6eyupub/uWOdq+Rl+Hgto3h9v7u2byYBH5dEQ==",
        "MEdTNhlEHhk4BBJDNxVdM1FASi4YAQJNJA5ABCYQVy4URA96FlMCVGwfWk0lWEgoHllG", "ppP0z6eDuqVsvJDzyljv3qae9M2nhrqgm/YS8/SvpWCmr/TGp4W6rJvL5b2B5RiX4eC0jdj29O7RRxLzyK+sl+ngv43U9vju00vlsIHu79Q=",
        "I0JNegRJCBk4DkFQdgtbJR9S", "pqP08qeHupNsvJPz8K+Yl9sX9Munsrqgm8zlsA==",
        "MEFGKBFGCANsTgMAJVhVM1H1lHoDTQJOKRhGHnZdCmQCF04pUOPaGTwKQFA/G1QlAg0Df0MFHg==", "pqn0xKe0up+byQgEc0kcM1HgvY3E9sQZjtwS88Kvo5foF/TKp7i6oZvyCARzShwzUeC9jcT2xBmO3BLzwa+kl9bguo3X9vTu0VESAWVcSw==",
        "PVZQLlBHBF4kHw==", "pqP0/aeJuqhsvKbzxq+vl9ngto3v",
        "N0VCNxVSVxlpWhZXdrqPYB5BRihQEFsZIRgIBHNKHDNUEg==", "ppP08qe4uqCb9eW9geUCYFQGBylQ49oZm/XlhoHkGHFHF/TEp5W6kHZLFxZyCx1l",
        "IkdRPxFF", "ppP0w6e3uqybww==",
        "PEJQMxM=", "pqn0z6e3uqCbzOWw",
        "IkNMKg==", "ppX0/Ke4upGb/w==",
        "PFZXORgBCE8pBUZX", "pqf0w6eJuqybyeW9dq+fl9ngsg==",
        "IVZWKRUBAktsGF5LIVheLwMXRiwVUxRWIg4=", "ppX0/Ke4upGb/xLzxq+tYKaj9MqnubqtbLyu882vrZft4L4=",
        "Nl5FLlBVAhktS1RWPx1WJA==", "pqn08KeBuq1svK7zwa+pl9k=",
        "JlhRMQMBGlElB1cEIhBRM1FHSzUeRE1QP0tbSnYZGCQEUk96H1NNWGwMQEsjCBgiEENXNhU=", "ppP0z6eDuqVsvKnz/6+sl+ngv43U9vju00vlsIHu79RR4LKN4/b47/K8lfP+r6lgpqf0z1D2/O7rvJrzx1jv56am9M+nh7qTm/I=",
        "PFJXPx9TTUokBEVBJA==", "pqn0wqeJTe7SvKrzxq+tl9nguo3t",
        "NVhWOBxETV0tBlNDM1gQckEXUHM=", "ppf0zKeGTe7XvJbzw6+kYFkFE3qniLqZm9gb",
        "PFZNO1BSGVY+Bg==", "ppb0+KeJupNsvKzzxq+Yl+U=",
        "OVJCNhlPChk+CltK", "pqX086e8Te7SvJrz8q+o",
        "IVZWKRU=", "ppX0/Ke4upGb/w==",
        "NlgDNR4=", "pqP0xKeIuqM=",
        "IltMLQ==", "pqP0yqe5uq0=",
        "IlJNPg==", "pp70xqe4uq6b/w==",
        "IlJNLlDD8a0=", "ppf086e9uq5sia6w",
        "P1gDPAJICFcoS1tXdhtXLh9SQC4VRQ==", "pqf0w6e+Te7bvKPz/ljv3qag9M+nsLqR",
        "PkdGNFBATV05Dl4EOQoYIVFQUTUFUU1bLR9GSDNYXikDRFc=", "ppD0z6eyuqRsvJTz/q+hl+sX9Mantbqgm/DlhIHZGJft4LCN5ffT7uu8mvPHWO/QpqIDjez2yu7kvKMEgd/v0aai9Pyni7qg",
        "IkNCLgMBCVg/A1BLNwpc", "pqv0z6e2Te7svJjzw6+Yl+jgvg==",
        "M1ZXORgBClAqHxJHORxdMw==", "ppD0z6eyuqBsvKzz/K+Yl+UX9Munurqnm/7ljg==",
        "NE9TNQJVTVgiDxJNOwhXMgU=", "pq70w6eHuqyb+xLzw6+hl+jgso3l9v0=",
        "OVhUeh1AA0A=", "pqz0xKe1",
        "IkNCKAQBAl9sDlNHPlhbLxVS", "pp30zae4uqWbwRLzza+kYKaQ9M+nsg==",
        "PFZIP1BVBVxsCF1AMws=", "pq70/Ke4upGbwRLzwq+fl+TgsI3p9vA=",
        "MlhHPwMBDF0oDlYEIhcYNBlSAz4CQAtNdksXFXILA2AFX0YzAgEBUD8fEk0lWFsvAV5GPg==", "ppf0z6eAup2b/hLz8a+tl+Lguo3tAbqlm/PlvYHt79imoxl6VRBJSndL5bCB0O/ppq70xKe1Te7YvKfz9K+Sl9bgtw==",
        "MlhTI1BVBVxsGFdQIhFWJwI=", "pqP0+KeLup6bwRLzwq+sl+PgsI3Y9vju5g==",
        "I1JCPlBSCE04AlxDJVheMh5aAy4YRE1aIAJCRjkZSiQ=", "ppD08qe4uqmbwRLzwq+ql+Lgi43l9scZm/XlsIHk79WmoA==",
        "IlJXLhlPCkpsGVdFMlja3OU=", "pqP0zqezuqqbw+WxgdIYl9HghI3Y9v3u2UvQuMI=",
        "P1hXegJEDF0tCV5BbFhWLwVfSjQXAQ5RLQVVQTI=", "pqv0ylD2yu7kvKvzxkIYl9jgto3tAbqqm/rljHavpJfhF/TOp4i6k5vL5bA=",
        "PFhQLlBCDEo4S0FUMxRUMw==", "pqP0xqe2upCb8uW5dq+sl+rgunqngbqdm/7lgoHh790=",
        "Jl5NKVBAA11sB11XJR1L", "ppf0w6eHuq6b/uWEge3v6lHgto3k9snu7byh88+vpQ==",
        "M1hQKVBSGVg+GBJGL1hbKBBHVz8C", "pqz0z6e6uqib8hLzx6+tl9Dguo3tAbqlm8/lvXavnJfZ4IQ=",
        "PFhQLlBUHlwoS1FLOxpXMw==", "pqP0/ae0uqeb+uWxgejv2aaqA43k9vbu1UvlhIHc79WmkfTDp7w=",
        "I1JANRdPBEMpDxJHNwtMM0sXBmtUUkgc", "pqP0wqe9uqybwRLz/6+ul+Tgt43lG00cfU9BAXM=",
        "Jl9CLlBVAhkvBEJd", "pqn0zlD28e7YvJDz/K+hl9Y=",
        "JVhMNlBSCE04AlxDJQ==", "pqP0yKeyupGb/uWOdq+jl+3guo3t",
        "JV9GehRTDF84", "pqP0wqe4uqyb8+Ww",
        "M1JNORgBHlw4H1tKMQs=", "pqP0yKeyupGb/uWOdq+Yl+jggo3l9vQ=",
        "Nl5FLlBMDFIpGQ==", "pq70/Ke4upGbwRLzyK+Sl9Hgtw==",
        "MFpMLx5VHg==", "pqz0xKe0uqCb/uWO",
        "MFNHehxEG1wgGBIMPhdPYBxWTSNZ", "pqv0zqe0upib8uWHdq+Ql+/gto3aAUXu17ys88JR",
        "I1ZKKRUBGVZsB1dSMxQYaB9SVT8CAQFWOw5AV38=", "pqv0zqeDuqWb/uWOdq+al+IX9PKnv7qtbEPltIHbGJfV4IGN7QG6pZv7EvPIr62X2eC6jeMI",
        "OENGNwM=", "ppP08qe4uqGb8uW5",
        "MFtPegNKBFc/", "pqz0xlD2+e7tvJXzz6+Yl+jgvg==",
        "MFtPegNRCFUgGA==", "pqz0xlD2+e7QvKXz/6+hl+w=",
        "NEFGKAlVBVAiDA==", "pqP0wae0uqU=",
        "MltGOwI=", "ppf0w6eGuqyb8g==",
        "Ml9MNQNETV8+BF8EIhBdYBZWTzYVUxQ=", "pqb0zae4upGb/xLzyK+sl+Pgv43Y9vTu2A==",
        "Ml9MKRVPVxlpWhZX", "ppf0y6e2upGb/ggEc0kcMw==",
        "IlJCKBNJ", "pqD0w6eFuqybwg==",
        "MFtP", "pqP0wae0uqU=",
        "k6u3ejNJAkopBQ==", "k6u3eqeIupmb+uWzgdDv1Q==",
        "P1hXegNOAV0=", "pqv0ylD2ze7SvKnz/q+hl+w=",
        "Ml9CKBFCGVw+GBJFOBwYMxpeTSk=", "pqT0xKe0uqCb/uWOdq+tl9DghI3p9s3u1byv",
        "MlhPNQJSTVgiDxJBMB5dIwVE", "ppH0y6eDuqCb9hLzw6+ol9XghI3o9vTu0Q==",
        "IkdGNhxS", "pqv0zaeIuqCb9g==",
        "IkdGNhwBGEkrGVNAMws=", "pp70yaeJuqyb+eW9dq+kl+bgio3p9vA=",
        "Ml9CKgREH0o=", "ppP08qeGuqCb9g==",
        "M1hQKRVS", "pqb0z6eAuqCb9g==",
        "PFhHPwM=", "pqn0/KewuqCb9g==",
        "JV5XNhVS", "pp30yqeJuqCb9g==",
        "PVJVPxxSTV8jGRJBNxtQYAJHRjYcARRWOUtGRSY=", "pp/0xKe0upNsvK7zza+kYKar9M2niE3u5byS88OvqpfT4LqN7QG6qJv+",
        "Ml9MNQNETVggBxJXPhdPLg==", "pqv0y6e2uqybwxLzxq+SYKas9MZQ9vnu0ryn8/Cvqpfo4L4=",
        "I1JONQZETVggBxJXPhdPLg==", "pqv0zqeAuqCbwxLzxq+SYKas9MZQ9vnu0ryn8/Cvqpfo4L4=",
        "NVhNPw==", "ppb0w6e0uqQ=",
        "PkdXMx9PHg==", "pqf0/qeIupGb/uW9ge3v6g==",
        "IVJRKR9PDFVsBldXJRlfJVEfTCoESAJXLQcb", "pqP0z6eyupub/xLzxq+hl9jguo3aAUXu0LyiBIHv79WmpvTOWQ==",
        "PllPI1BHAktsH1pBdg9ROhBFR3oeQABcKEsaSyYMUS8fVk9z", "pp/0/VD28e7rvKfz96+lYKam9POnvE0Rm/fltHavr5fk4LKN5Ag=",
        "JlhRMQMBC1Y+S1pLIVhVIR9OAz4RWB4ZZA5fVCIBGH1RWUx6FU8JEA==", "pqv0wae/uq1svKvzyK+hl+wX9M6nhrqsm/gS8/yvn5fSFwuN2Pb07utLDwSB6e/cpq4DjdH2+O7vQg==",
        "JFlXMxwBGVEpS1dKMlhXJlESEn4D", "ppX0yVD2zO7ZvJEEgezv2aai9MdQBFwdPw==",
        "P1gDPx5FTV0tH1c=", "pqb0xqe4Te7mvKLz/q+hl+sX9PunuLqsm/Y=",
        "Ol5NPlBOCxkvBFZB", "ppb0z6ezTe7YvJXzw6+r",
        "k62CejlPHk0tBUY=", "k62Ceqe/uqCb8uW3geE=",
        "gai3/lByBVY+HxJTOQpc", "gai3/lD28+7VvK7zwljv56aR9PKntQ==",
        "JlhRMQMBH1ArA0YENw9ZOV0XRiwVT01OJR9aBDgXGCkfQ0YoHkQZF2wqEkg5Fl9gElhHP0oBHlwiDxJNIlhZM1FDRiIEAQJLbApBBDdYaRJf", "ppX0z6ewuqpsvKzzz6+rbFHgsY3tAbqom/flvXavqJfo4ION6PbF7uy8qgp2r6yX1uC2jeMBuqmbw+WxgeICYKae9M+nvbqum/LluXavqJfk4ImN5QG6opvz5YOB2e/YUeCzjeUBuqJhOmAK",
        "MBdUNQJFTUAjHhJHPhdXMxQZAxMEARpWPgBBBDceTCUDF1o1BQEdTC4HW1c+WEwoFBdFMxxETVYiS3VNIjBNIl8XYnocTgNeKRkSUzkKXGAYRAMyEVMJXD5LRkt2H00lAkQPehFPCRk4A1cEOx1LMxBQRnoTQAMZLg4SVjMZXGAYWQMuGERNSTkJXk01WF4pHVIN", "pqn0w6e9uq1svJvzx6+tl+bgi43p9vAXbLym88+vqGCmlfTPp7C6qpvBEvPGr6+X2eC6eqeIuqebz+WMgdnv3qau9MdQ9v3u5kvlsIHf79WmpvT/UPb8FAsCRmwjGhZgpqn0w6e9uq1svKLz/q+tl+rgt3qnhrqQm/8S88+vrZfb4It6p726mZv85Y16WO/Vpqf08FD2+e7YvKfzxa+al+UX9MqnhbqQm8MS88qvn5fZ4LaN4AG6qJvM5bGB6e/lUeC3jdb29O7dvKfz/q+hbg==",
        "JV9GegdOH11sQ1NQdhRdIQJDA25QTQhNOA5AV3YXSmAVXkQzBFJE", "pqP0xKe4uqWb/xIMgeTv5Kag9M+ni00NbLyi88Ovkpfo4LaN2gG6qZv+EvP3r5yX2eC2jdoI",
        "gaiy21ByCFxsHFpFIlhMKBQXUzYRWAhLbBxbSDpYSyUU", "gaiy21D28e7kvKLzw6+SYKap9M5Q9vnu5byl8/Gvp2CmrvTyp7G6rQ==",
        "gait21BiH1wtH1cEIhBdYBJYRz8=", "gait21D29O7qvKvz/q+SYKaj9P2ntLqq",
        "JV9GehdIC01sAkEEMxVINAgZAxsURU1KIwZXUD4RVidRUUooA1U=", "pqP0xKeLupmb/xLz/q+hl9bgt3RQ9sru2byh88tY796movT7p7i6nZvy5bl2r6aX2OC3jeU=",
        "JU5TP1BYAkw+S1NHNR1LM1FUTD4VARlWbBhbQzhYEC8fVEZ6FUAOUWwfW0kzWEwoFBdCKgABAkkpBUEN", "pqv0zqeGuqWb8uW3dq+ol9sX9P2ntLqqbLym88SvoZfY4Ld6p7q6qpvyEvPKr6+X2+C2je0BRe7ovJDzy1jv0Kag9PBQ9vzu17yuBIHc7+qmrvTNp7VN7uW8rgSB7O/epp70zaeGRA==",
        "JlhRMRlPCtvMzQ==", "pp/0yKeDj7nq",
        "JV9GehNOCVxsAkEEJB1ZJAgW", "pqP0/ae0uqpsvKzzw6+jl+4W",
        "gaiw/lByBVg+DhJQPh0YNBRPVw==", "gaiw/lD2xO7VvJjzw6+bYKaj9MKnhrqYm/M=",
        "gai36VByBVg+DhJQPh0YESM=", "gai36VD2xO7VvJjzw6+bYKajDgsi",
        "gaiw0VBiAkk1", "gaiw0VD2+e7uvJjz8a+s",
        "P1JUehdIC00=", "pqn08KeBuq1svKXzxa+Rl+U=",
        "gai2wlBiAl0pGBJtdhVZJBQXC39BBR4Q", "gai2wlD2yu7ZvKHzz6+lYKae9MOnh7qRm8HlvXZQHXFVRAo=",
        "P1gDOR9FCEpsEldQ", "ppX0z6eyTe7cvKvzyVjv56ai9MmnuLqk",
        "k5CqejRUHVUlCFNQMw==", "k5CqeqeIuqKbz+WxgeQ=",
        "Il9MLQ==", "pqP0/Kezuq0=",
        "JVJOKhxAGVw/", "pp30y6eBuqCb/uWO",
        "JVJOKhxAGVxsBVNJMw==", "pp70x1D2+e7mvKPz9q+hl9s=",
        "gaix5FByDE8pS1NXdhkYNBRaUzYRVQg=", "gaix5FD2xO7SvKvz/q+sYKas9PCnsLqZm/Lljg==",
        "JV9GehlPGVw+BVdQdhFLYB9SRj4VRU1NI0tAQTccGDQZUgMqBUMBUD8DV0B2HlEsFBdFMwJSGQ==", "ppH08qe4uqNsvKLzz6+Yl+ngi43Q9vUZm/Dlt4HhGJft4ISN2Pb47txL5YOB7e/TpqoDjeD2xxmb/+WDge3v0aaSA43Z9snu2bya8/evpQ==",
        "JV9GehZIAVxsAkEEMA1ULFFYRXoTTglcP0USdjMVVzYUF0w2FAECVykYEk04WEwoFBdGPhlVAktsDVtWJQw=", "pqP0/ae0uqibzhLzyK+kl+EX9Munhrqsm/jlvYHlFmCmkPTPp7K6pGy8rPPDr6+X1uC6je0BuqCbwuWEgeHv3VHgso3S9vju5Lyo",
        "MEMDNhVAHk1sXxJIMwxMJQNEAzUCAQlQKwJGVw==", "pqv0/qe2uqybwRIQdq+ol+TgiY3p9vju5kvltIHtGJfQ4IeN2Pb47uY=",
        "JVgDKgVDAVA/AxJQPh0YNx5FR2B6EEMZGApCBHQ7VzAIF1cyFQELUCAOEApcShZgJVZTelJuHVwiS3VNIjBNIlMXQjQUAR5QKwUSTThYUSZRVlAxFUVDM39FEnczFF0jBRdCNhwBGVEpS0ZBLgwYNBlSUT9cAQlcIA5GQXYRTGxRVk0+UFEMSjgOHC5iVhgUEEcDeDNOAFQlHxJHPhlWJxREAXZQQANdbApVRT8WGDQeF0A1HkcESyFFOBF4WHkmBVJRehFDAkw4SwcEOxFWNQVSUHoESQgZOwRAQHYPVzIaRAM8H1NNXDoOQF05Fl1u", "pqz0yae4Te7QvJbz/q+Zl+wX9Mqni03u2Lys88+vpJflDSlrXgG6pZv+5bOB3u/ZpqoDjdL28RluvKbz9K+Sl9bgiXqntbqem/7ltYHdGm57BQ16p726rJv85YKB4e/dUeCBjewBT+7ovJjzz6+vl9sXZDMEaRhbbkcS88Ovppfb4LSN4fbF7tW8rwSB6O/dUeCFjdj29O7WRTgXeFjv3qaW9MSngbqgm/YS8/+vpWCmp/TwUPb27tBL5bCB4O/nppb0wlwBuqeb/uWzgd/v2aaqA43l9vPu37yj88+vn5fo4L50ehVDGZv35bGB7+/mpq70x1D2z+7QS3FLOxVRNFFUSzseRghKYEvlsYHR79WmpgON6/b+7tVL5biB6O/ppp8NUEUPTe7cvKXz/q+hYKam9PinibqjbF4S88Wvn5fk4Il6p7W6p5vy5biB7BiX0+C2jeH2/u7mS+W0gd7v3FHguI3l9vHu0UU=",
        "gaiw0VAQQxkPBEJddgxQJVFRSjYV", "gaiw0VAQQxmb/+WGgdLv56adA43k9sru2byj8/M=",
        "gaivylATQxkDG1dKdj9RNDlCQQ==", "gaivylATQxmbz+WOgeHv16adAx0ZVSVMLg==",
        "UVZNPlAEXB0/S19LJB0=", "UeC2jdL2+O7fSxcVcgs=",
        "N1hRYFAEXB0/", "pqb086ewuqCb9wgEc0kcMw==",
        "Il9CKBlPChklGFwDIlhILwJESjgcRE1RKRlXCnYsUCVRQ0YiBAEaWD9LUUsmEV0k", "pqf0w1D2/e7ovJvz/ljv3Kae9PCngk3u0ryp88avp25R4LeN6PbK7u28qgSB7O/VppX08KeG",
    )

    private val K = byteArrayOf(113, 55, 35, 90, 112, 33, 109, 57, 76, 107, 50, 36, 86, 120, 56, 64)
    private val cache = HashMap<Int, String>()

    /** The text [id] in the app's language; [args] fill its %1$s, %2$s… */
    fun t(id: Int, vararg args: Any?): String = inLang(id, Lang.isHebrew, *args)

    /** The text [id] in Hebrew or in English, whatever the app's language. */
    fun inLang(id: Int, hebrew: Boolean, vararg args: Any?): String {
        val i = id * 2 + if (hebrew) 1 else 0
        val s = cache.getOrPut(i) { decode(D[i]) }
        return if (args.isEmpty()) s else String.format(java.util.Locale.ROOT, s, *args)
    }

    private fun decode(s: String): String {
        val b = java.util.Base64.getDecoder().decode(s)
        for (j in b.indices) b[j] = (b[j].toInt() xor K[j % K.size].toInt()).toByte()
        return String(b, Charsets.UTF_8)
    }

    /** How many texts there are (for tests). */
    val size: Int get() = D.size / 2
}
