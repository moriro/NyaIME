package com.kingzcheung.xime.settings

/**
 * 内置按键符号预设方案，可直接一键应用或在代码编辑器里二次修改。
 */
internal object KeySymbolPresets {
    data class Preset(
        val id: String,
        val name: String,
        val description: String,
        val code: String?, // null 表示恢复 NyaIME 默认
        val fourWay: Boolean = false,
    )

    val all: List<Preset> = listOf(
        Preset(
            id = "cyime_default",
            name = "NyaIME 默认",
            description = "恢复默认上下角标，清空额外长按符号",
            code = null,
        ),
        Preset(
            id = "octa_26_ime",
            name = "26键 米字拂动",
            description = "适用于中日英：9 点顺时针 8 方位完整符号、数字分数与 \\ime 编辑动作",
            fourWay = true,
            code = """
# 26键 米字拂动
# 适用于中日英
# 槽位顺序：←;↖;↑;↗;→;↘;↓;↙

# 第一排
q = \imeEsc;～;~;^;\imeMenu;\t;\imeTab;\imeShift
w = \imeSwitchIme;\\;`;/;\imeSwitchLang;\imeNumber;\imeHideKeyboard;\imeSymbol
e = ¦;‖;|;∣;\imeLineEnd;\imeEnd;\imeEditPanel;\imeSelectLineEnd
r = ≠;≈;=;≡;∝;≜;≌;∽
t = 〖;【;[;「;『;〔;［;｢
y = 〗;】;];」;』;〕;］;｣
u = ≪;《;<;〈;≤;≮;‹;«
i = ≫;》;>;〉;≥;≯;›;»
o = ｛;⟨;{;⌈;⌊;⊂;⊆;∈
p = ｝;⟩;};⌉;⌋;⊃;⊇;∉

# 第二排
a = \imeSelectAll;©;@;®;™;\imeHome;\imeLineStart;\imeSelectLineStart
s = \imeSplit;№;#;%;‰;§;\imeVoice;¶
d = \imeDelete;¥;${'$'};€;£;¢;\imeForwardDelete;￥
f = \s;‾;_;＿;\w;\imeSpace;﹏;﹍
g = \imeCursorLeft;&;\imeCursorUp;※;\imeCursorRight;\imeSelectRight;\imeCursorDown;\imeSelectLeft
h = ←;–;-;—;→;↔;－;⇒
j = ±;×;+;÷;∞;√;∑;∓
k = ⁽;（;(;₍;∩;∀;∧;∵
l = ⁾;）;);₎;∪;∃;∨;∴

# 第三排
z = \imeUndo;★;*;☆;\imeRedo;✦;\imeUndoClear;•
x = \imeCut;“;";”;″;\imeClearAll;\imeClear;＂
c = \imeCopy;‘;';’;′;℃;℉;°
v = \imePaste;\imeClipboard;:;：;\imePastePlain;∶;∷;⋮
b = ；;、;\;;·;…;▪;◦;▫
n = ！;¡;!;‼;⁉;\imeEnter;\imeNewline;\imeSend
m = ？;¿;?;⁇;⁈;π;Ω;μ

# 数字行
1 = ①;⑴;¹;½;Ⅰ;壹;₁;❶
2 = ②;⑵;²;⅔;Ⅱ;贰;₂;❷
3 = ③;⑶;³;⅓;Ⅲ;叁;₃;❸
4 = ④;⑷;⁴;¼;Ⅳ;肆;₄;❹
5 = ⑤;⑸;⁵;⅝;Ⅴ;伍;₅;❺
6 = ⑥;⑹;⁶;⅚;Ⅵ;陆;₆;❻
7 = ⑦;⑺;⁷;⅞;Ⅶ;柒;₇;❼
8 = ⑧;⑻;⁸;⅛;Ⅷ;捌;₈;❽
9 = ⑨;⑼;⁹;¾;Ⅸ;玖;₉;❾
0 = ⓪;⑩;⁰;ⁿ;Ⅹ;零;₀;∅

# 逗号句号
, = ,;、;，;；;\;;：;:;·
. = .;？;。;！;…;\n;—;/
            """.trimIndent(),
        ),
        Preset(
            id = "gboard_26",
            name = "26键 Gboard",
            description = "Gboard 26键符号、数字分数与句号快捷标点",
            fourWay = true,
            code = """
# 26键
# 第一排
q = ;~
w = ;`
e = ;|
r = ;=
t = ;[
y = ;]
u = ;<
i = ;>
o = ;{
p = ;}

# 第二排
a = ;@
s = ;#
d = ;${'$'}
f = ;_
g = ;&
h = ;-
j = ;+
k = ;(
l = ;)

# 第三排
z = ;*
x = ;"
c = ;'
v = ;:
b = ;\;
n = ;!
m = ;?

# 数字行
1 = ¹;½;⅓;¼;⅛
2 = ²;⅔
3 = ³;¾;⅜
4 = ⁴
5 = ⁵;⅝
6 = ⁶
7 = ⁷;⅞
8 = ⁸
9 = ⁹
0 = ⁰;ⁿ;∅

# 逗号句号
, = ，
. = 。;?;!;,;\;;:;';";(;);-;/;@;#;&;%;+
            """.trimIndent(),
        ),
        Preset(
            id = "gboard_26_accents",
            name = "26键 Gboard 音节",
            description = "Gboard 26键符号 + 完整拉丁变音字母长按菜单",
            fourWay = true,
            code = """
# 中文26键
# 第一排
q = ;~
w = ;`
e = ;|;;é;è;ê;ë;ē;ė;ę;ě;ĕ;ə
r = ;=;;ř;ŕ
t = ;[;;ť;þ;ț;ţ
y = ;];;ÿ;ý
u = ;<;;ú;û;ü;ù;ū;ŭ;ů;ű;ų
i = ;>;;í;î;ì;ĭ;ī;ï;ĩ;ĳ;į;ı
o = ;{;;ó;ô;ö;ò;œ;ø;ō;õ;ő;º
p = ;}

# 第二排
a = ;@;;á;à;â;ä;æ;ã;å;ā;ă;ą;ª
s = ;#;;ß;ś;š;ş;ș
d = ;${'$'};;ď;đ;ð
f = ;_
g = ;&;;ğ;ģ
h = ;-;;ħ
j = ;+;;ĵ
k = ;(;;ķ
l = ;);;ł;ľ;ĺ;ļ

# 第三排
z = ;*;;ž;ź;ż
x = ;"
c = ;';;ç;ć;č
v = ;:
b = ;\;
n = ;!;;ñ;ń;ň;ņ
m = ;?

# 数字行
1 = ¹;½;⅓;¼;⅛
2 = ²;⅔
3 = ³;¾;⅜
4 = ⁴
5 = ⁵;⅝
6 = ⁶
7 = ⁷;⅞
8 = ⁸
9 = ⁹
0 = ⁰;ⁿ;∅

# 逗号句号
, = ，
. = 。;?;!;,;\;;:;';";(;);-;/;@;#;&;%;+
            """.trimIndent(),
        ),
        Preset(
            id = "vertical_flick",
            name = "上下拂动预设",
            description = "适配「上下拂动输入」：上拂常用标点/数字，下拂配对符号与快捷动作",
            fourWay = true,
            code = """
# 上下拂动预设（槽位：左;上;右;下，上下拂动优先使用上/下槽位）
q = ;1;;~
w = ;2;;`
e = ;3;;|
r = ;4;;=
t = ;5;;[
y = ;6;;]
u = ;7;;<
i = ;8;;>
o = ;9;;{
p = ;0;;}

a = ;@;;\imeSelectAll
s = ;#;;、
d = ;￥;;${'$'}
f = ;_;;——
g = ;&;;·
h = ;-;;—
j = ;+;;±
k = ;（;;(
l = ;）;;)

z = ;*;;\imeUndo
x = ;“;;\imeCut
c = ;”;;\imeCopy
v = ;：;;\imePaste
b = ;；;;\;
n = ;！;;!
m = ;？;;?
            """.trimIndent(),
        ),
        Preset(
            id = "cross_flick",
            name = "十字拂动预设",
            description = "适配「十字拂动输入」：9 点顺时针（左、上、右、下）填满符号与常用操作",
            fourWay = true,
            code = """
# 十字拂动预设（9 点顺时针：左;上;右;下）
q = ~;1;`;！
w = @;2;、;·
e = |;3;€;…
r = =;4;≈;≠
t = [;5;【;「
y = ];6;】;」
u = <;7;《;〈
i = >;8;》;〉
o = {;9;｛;『
p = };0;｝;』

a = \imeSelectAll;@;·;\imeHome
s = §;#;${'$'};￥
d = ${'$'};￥;¥;\imeDelete
f = _;—;——;\imeEnd
g = &;%;‰;\imeCursorLeft
h = -;—;–;\imeCursorRight
j = +;±;×;÷
k = (;（;[;【
l = );）;];】

z = \imeUndo;*;×;\imeRedo
x = \imeCut;“;”;"
c = \imeCopy;‘;’;\imePastePlain
v = \imePaste;:;：;\imeClipboard
b = \imeClipboard;\;;；;、
n = !;！;\imeNewline;\imeSend
m = ?;？;…;\imeClearAll

1 = ¹;①;½;\imeHome
2 = ²;②;⅓;\imeEnd
3 = ³;③;¼;\imeUndo
4 = ⁴;④;¾;\imeRedo
5 = ⁵;⑤;‰;\imeSelectAll
6 = ⁶;⑥;°;\imeCopy
7 = ⁷;⑦;℃;\imeCut
8 = ⁸;⑧;±;\imePaste
9 = ⁹;⑨;×;\imeClipboard
0 = ⁰;⓪;÷;\imeClear
, = 、;，;·;…
. = 。;.;…;：
            """.trimIndent(),
        ),
        Preset(
            id = "octa_flick",
            name = "米字拂动预设",
            description = "适配「米字拂动输入」：9 点顺时针 8 方位填满符号、数学与编辑操作",
            fourWay = true,
            code = """
# 米字拂动预设（9 点顺时针：左;左上;上;右上;右;右下;下;左下）
q = ~;～;1;¹;`;·;!;！
w = @;、;2;²;…;·;`;~
e = |;｜;3;³;€;£;¥;￥
r = =;＝;4;⁴;≠;≈;≤;≥
t = [;【;5;⁵;「;『;〈;《
y = ];】;6;⁶;」;』;〉;》
u = <;《;7;⁷;≤;←;↑;↓
i = >;》;8;⁸;≥;→;↔;⇒
o = {;｛;9;⁹;°;℃;‰;%
p = };｝;0;⁰;∞;∅;√;π

a = \imeSelectAll;@;α;β;γ;δ;\imeHome;\imeCursorLeft
s = §;#;σ;Σ;${'$'};￥;¥;\imeSwitchIme
d = ${'$'};￥;¥;€;£;¢;\imeDelete;\imeClear
f = _;—;——;–;-;~;\imeEnd;\imeCursorRight
g = &;%;‰;§;¶;†;‡;•
h = -;—;–;~;±;×;÷;=
j = +;±;×;÷;=;≠;≈;∞
k = (;（;[;【;{;｛;<;《
l = );）;];】;};｝;>;》

z = \imeUndo;\imeRedo;*;×;÷;±;\imeClear;\imeUndoClear
x = \imeCut;“;”;";‘;’;';\imeClearAll
c = \imeCopy;\imePastePlain;‘;’;';“;”;"
v = \imePaste;\imeClipboard;:;：;\;;；;、;·
b = \imeClipboard;\;;；;:;：;、;，;。
n = !;！;?;？;…;——;\imeNewline;\imeSend
m = ?;？;!;！;。;，;、;\imeSymbol

1 = ¹;₁;①;Ⅰ;½;⅓;¼;\imeHome
2 = ²;₂;②;Ⅱ;⅔;⅖;‰;\imeEnd
3 = ³;₃;③;Ⅲ;¾;⅗;°;\imeUndo
4 = ⁴;₄;④;Ⅳ;⅘;℃;§;\imeRedo
5 = ⁵;₅;⑤;Ⅴ;⅙;±;¶;\imeSelectAll
6 = ⁶;₆;⑥;Ⅵ;⅚;×;†;\imeCopy
7 = ⁷;₇;⑦;Ⅶ;⅛;÷;‡;\imeCut
8 = ⁸;₈;⑧;Ⅷ;⅜;≠;≈;\imePaste
9 = ⁹;₉;⑨;Ⅸ;⅝;≤;≥;\imeClipboard
0 = ⁰;₀;⓪;Ⅹ;⅞;∞;∅;\imeClear
, = 、;，;,;·;…;\;;；;\s
. = 。;.;…;：;:;!;！;\w
            """.trimIndent(),
        ),
        Preset(
            id = "long_press_bubble",
            name = "长按气泡预设",
            description = "适配「长按气泡」：每键汇集完整全半角标点、括号、数学符号与编辑操作",
            code = """
# 长按气泡预设（按从上到下、从左到右排列）
q = 1;~;～;¹;½;¼
w = 2;`;、;²;⅔;·
e = 3;|;｜;³;€;£
r = 4;=;＝;⁴;≠;≈;≤;≥
t = 5;[;【;「;『;⁵
y = 6;];】;」;』;⁶
u = 7;<;《;〈;←;↑;⁷
i = 8;>;》;〉;→;↓;⁸
o = 9;{;｛;°;℃;⁹
p = 0;};｝;∅;∞;⁰

a = @;\imeSelectAll;\imeHome;α;β;·
s = #;§;σ;Σ;%;‰
d = ￥;${'$'};¥;€;£;¢
f = _;——;—;–;\imeEnd
g = &;%;‰;·;•;★
h = -;—;–;~;±;×
j = +;±;×;÷;=;≠
k = （;(;【;[;《;<
l = ）;);】;];》;>

z = *;\imeUndo;\imeRedo;×;÷;·
x = “;”;";\imeCut;‘;’
c = ‘;’;';\imeCopy;\imePastePlain
v = ：;:;\imePaste;\imeClipboard
b = ；;\;;、;，;。;…
n = ！;!;？;?;…;·
m = ？;?;！;!;。;……
            """.trimIndent(),
        ),
        Preset(
            id = "gboard_alphabet",
            name = "Gboard Alphabet",
            description = "Gboard 英文符号与数字分数、句号快捷标点",
            code = """
# Gboard Alphabet
q = ~
w = `
e = |
r = =
t = [
y = ]
u = <
i = >
o = {
p = }

a = @
s = #
d = $
f = _
g = &
h = -
j = +
k = (
l = )

z = *
x = "
c = '
v = :
b = \;
n = !
m = ?

1 = ¹;½;⅓;¼;⅛
2 = ²;⅔
3 = ³;¾;⅜
4 = ⁴
5 = ⁵;⅝
6 = ⁶
7 = ⁷;⅞
8 = ⁸
9 = ⁹
0 = ⁰;ⁿ;∅
. = ?;!;,;\;;:;';";(;);-;/;@;#;&;%;+
            """.trimIndent(),
        ),
        Preset(
            id = "gboard_zh_cn",
            name = "Gboard 简体中文",
            description = "Gboard 简体中文全角/半角配对符号、数字分数与常用中文句号标点",
            code = """
# Gboard 简体中文
q = ～;~
w = 、;`
e = ｜;|
r = =;＝
t = 【;[;「
y = 】;];」
u = 《;<;〈
i = 》;>;〉
o = ｛;{;『
p = ｝;};』

a = @
s = #
d = ￥;${'$'};¥
f = _;——
g = &;、
h = -;—;–
j = +;±
k = （;(
l = ）;)

z = *;×
x = “;”;"
c = ‘;’;'
v = ：;:
b = ；;\;
n = ！;!
m = ？;?

# 数字行
1 = ¹;½;⅓;¼;⅛
2 = ²;⅔
3 = ³;¾;⅜
4 = ⁴
5 = ⁵;⅝
6 = ⁶
7 = ⁷;⅞
8 = ⁸
9 = ⁹
0 = ⁰;ⁿ;∅

# 逗号句号行
, = ，;、
. = 。;……;？;！;，;、;：;；;“;”;（;）;《;》;——
            """.trimIndent(),
        ),
        Preset(
            id = "gboard_alphabet_accents",
            name = "Gboard Alphabet 音节",
            description = "Gboard 英文符号 + 完整拉丁变音字母长按菜单",
            code = """
# Gboard Alphabet 音节
q = ~
w = `
e = |;é;è;ê;ë;ē;ė;ę;ě;ĕ;ə
r = =;ř;ŕ
t = [;ť;þ;ț;ţ
y = ];ÿ;ý
u = <;ú;û;ü;ù;ū;ŭ;ů;ű;ų
i = >;í;î;ì;ĭ;ī;ï;ĩ;ĳ;į;ı
o = {;ó;ô;ö;ò;œ;ø;ō;õ;ő;º
p = }

a = @;á;à;â;ä;æ;ã;å;ā;ă;ą;ª
s = #;ß;ś;š;ş;ș
d = ${'$'};ď;đ;ð
f = _
g = &;ğ;ģ
h = -;ħ
j = +;ĵ
k = (;ķ
l = );ł;ľ;ĺ;ļ

z = *;ž;ź;ż
x = "
c = ';ç;ć;č
v = :
b = \;
n = !;ñ;ń;ň;ņ
m = ?

1 = ¹;½;⅓;¼;⅛
2 = ²;⅔
3 = ³;¾;⅜
4 = ⁴
5 = ⁵;⅝
6 = ⁶
7 = ⁷;⅞
8 = ⁸
9 = ⁹
0 = ⁰;ⁿ;∅
. = ?;!;,;\;;:;';";(;);-;/;@;#;&;%;+
            """.trimIndent(),
        ),
    )

    fun byId(id: String): Preset? = all.firstOrNull { it.id == id }

    fun allWithUserPresets(context: android.content.Context, rootDir: java.io.File = context.filesDir): List<Preset> {
        val byId = LinkedHashMap<String, Preset>()
        all.forEach { byId[it.id] = it }
        val entries = NyaimeConfigDirs.listMergedEntries(
            context = context,
            rootDir = rootDir,
            category = ConfigCategory.KEY_EXTS,
            extensions = setOf(".txt", ".yaml", ".yml"),
        )
        for (entry in entries) {
            if (!entry.isUserOverride) continue
            val doc = AnnotatedYamlHeader.parse(entry.content)
            val baseName = entry.fileName.substringBeforeLast('.')
            val id = "user_${baseName.lowercase().replace(Regex("[^a-z0-9_]+"), "_")}"
            val displayName = doc.metadata.resolveDisplayName(fallback = baseName)
            byId[id] = Preset(
                id = id,
                name = displayName,
                description = doc.metadata.extra["description"] ?: "用户按键扩展 (${entry.fileName})",
                code = doc.body.ifBlank { entry.content },
                fourWay = doc.metadata.extra["four_way"]?.equals("false", ignoreCase = true) != true,
            )
        }
        return byId.values.toList()
    }
}
