package com.kingzcheung.xime.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.Typeface
import android.view.ViewGroup
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.WrapText
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.rosemoe.sora.event.ContentChangeEvent
import io.github.rosemoe.sora.langs.textmate.TextMateColorScheme
import io.github.rosemoe.sora.langs.textmate.TextMateLanguage
import io.github.rosemoe.sora.langs.textmate.registry.FileProviderRegistry
import io.github.rosemoe.sora.langs.textmate.registry.GrammarRegistry
import io.github.rosemoe.sora.langs.textmate.registry.ThemeRegistry
import io.github.rosemoe.sora.langs.textmate.registry.model.ThemeModel
import io.github.rosemoe.sora.langs.textmate.registry.provider.AssetsFileResolver
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.widget.EditorSearcher
import io.github.rosemoe.sora.widget.component.Magnifier
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme
import org.eclipse.tm4e.core.registry.IThemeSource

/**
 * 通用带行号 + 内置查找栏的多行文本/代码编辑器（基于 Sora CodeEditor）。
 */
@Composable
internal fun NumberedSearchableEditor(
    text: String,
    onTextChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    editable: Boolean = true,
    isYaml: Boolean = false,
    placeholderQuery: String = "在文本中搜索…",
    searchVisible: Boolean = true,
) {
    val context = LocalContext.current
    val isEditable = editable
    var searchQuery by remember { mutableStateOf("") }
    var findExpanded by remember(searchVisible) { mutableStateOf(searchVisible) }
    var wordWrap by remember { mutableStateOf(false) }
    var copiedJustNow by remember { mutableStateOf(false) }
    var editorRef by remember { mutableStateOf<CodeEditor?>(null) }
    val latestOnTextChange by rememberUpdatedState(onTextChange)
    var suppressChangeCallback by remember { mutableStateOf(false) }
    val lineCount = remember(text) { text.count { it == '\n' } + 1 }

    val darkMode = com.kingzcheung.xime.settings.SettingsPreferences.getDarkMode(context)
    val isDark = when (darkMode) {
        1 -> true
        0 -> false
        else -> isSystemInDarkTheme()
    }
    val calmBgArgb = if (isDark) 0xFF1A1C1E.toInt() else 0xFFFAF9F6.toInt()
    val calmFgArgb = if (isDark) 0xFFDCE0E6.toInt() else 0xFF24292F.toInt()
    val calmGutterBgArgb = if (isDark) 0xFF202326.toInt() else 0xFFF3F1EC.toInt()
    val calmLineNumArgb = if (isDark) 0xFF8B949E.toInt() else 0xFF6E7781.toInt()
    val calmCurrentLineArgb = if (isDark) 0xFF24282D.toInt() else 0xFFF1EFE9.toInt()
    val calmMatchArgb = if (isDark) 0x55FFD54F.toInt() else 0x66FFE082.toInt()
    val targetThemeName = if (isDark) "Dark" else "Light"

    val textmateReady = remember(isYaml, targetThemeName) {
        if (!isYaml) false
        else runCatching {
            val appCtx = context.applicationContext
            FileProviderRegistry.getInstance().addFileProvider(AssetsFileResolver(appCtx.assets))
            val themeReg = ThemeRegistry.getInstance()
            themeReg.loadTheme(
                ThemeModel(
                    IThemeSource.fromInputStream(
                        FileProviderRegistry.getInstance().tryGetInputStream("textmate/themes/light.json"),
                        "light.json",
                        null,
                    ),
                    "Light",
                ),
            )
            themeReg.loadTheme(
                ThemeModel(
                    IThemeSource.fromInputStream(
                        FileProviderRegistry.getInstance().tryGetInputStream("textmate/themes/dark.json"),
                        "dark.json",
                        null,
                    ),
                    "Dark",
                ),
            )
            themeReg.setTheme(targetThemeName)
            GrammarRegistry.getInstance().loadGrammars("textmate/languages.json")
            true
        }.getOrDefault(false)
    }

    LaunchedEffect(editorRef, searchQuery) {
        val ed = editorRef ?: return@LaunchedEffect
        val q = searchQuery
        if (q.isEmpty()) {
            runCatching { ed.searcher.stopSearch() }
        } else {
            runCatching {
                ed.searcher.search(q, EditorSearcher.SearchOptions(true, false))
            }
        }
    }

    LaunchedEffect(editorRef, text) {
        val ed = editorRef ?: return@LaunchedEffect
        val current = ed.text.toString()
        if (current != text) {
            suppressChangeCallback = true
            runCatching { ed.setText(text) }
            suppressChangeCallback = false
        }
    }

    LaunchedEffect(editorRef, editable) {
        editorRef?.editable = editable
    }

    LaunchedEffect(editorRef, wordWrap) {
        editorRef?.isWordwrap = wordWrap
    }

    LaunchedEffect(copiedJustNow) {
        if (copiedJustNow) {
            kotlinx.coroutines.delay(1400L)
            copiedJustNow = false
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Text(
                        text = "$lineCount 行",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                if (isYaml) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    ) {
                        Text(
                            text = "YAML",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (wordWrap) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { wordWrap = !wordWrap },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.WrapText,
                            contentDescription = "自动换行",
                            tint = if (wordWrap) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "换行",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (wordWrap) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            val cm = context.getSystemService(ClipboardManager::class.java)
                            cm?.setPrimaryClip(ClipData.newPlainText("NyaIME Editor", text))
                            copiedJustNow = true
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (copiedJustNow) Icons.Default.Check else Icons.Default.ContentCopy,
                            contentDescription = "复制全部",
                            tint = if (copiedJustNow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (copiedJustNow) "已复制" else "复制",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (copiedJustNow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (findExpanded) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { findExpanded = !findExpanded },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "查找",
                            tint = if (findExpanded) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "查找",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (findExpanded) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (findExpanded) {
            EditorFindBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                onPrevious = {
                    if (searchQuery.isNotEmpty()) runCatching { editorRef?.searcher?.gotoPrevious() }
                },
                onNext = {
                    if (searchQuery.isNotEmpty()) runCatching { editorRef?.searcher?.gotoNext() }
                },
                placeholder = placeholderQuery,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .defaultMinSize(minHeight = 200.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
        ) {
            AndroidView(
                factory = { ctx ->
                    CodeEditor(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        setEditable(isEditable)
                        typefaceText = Typeface.MONOSPACE
                        setTextSize(13f)
                        tabWidth = 4
                        isLineNumberEnabled = true
                        isWordwrap = wordWrap
                        isHighlightCurrentLine = true
                        nonPrintablePaintingFlags = 0
                        runCatching { getComponent(Magnifier::class.java).setEnabled(false) }

                        if (textmateReady) {
                            runCatching {
                                colorScheme = TextMateColorScheme.create(ThemeRegistry.getInstance())
                                setEditorLanguage(TextMateLanguage.create("source.yaml", false))
                            }
                        }
                        runCatching {
                            colorScheme.setColor(EditorColorScheme.WHOLE_BACKGROUND, calmBgArgb)
                            colorScheme.setColor(EditorColorScheme.TEXT_NORMAL, calmFgArgb)
                            colorScheme.setColor(EditorColorScheme.LINE_NUMBER_BACKGROUND, calmGutterBgArgb)
                            colorScheme.setColor(EditorColorScheme.LINE_NUMBER, calmLineNumArgb)
                            colorScheme.setColor(EditorColorScheme.CURRENT_LINE, calmCurrentLineArgb)
                            colorScheme.setColor(EditorColorScheme.MATCHED_TEXT_BACKGROUND, calmMatchArgb)
                        }
                        setEditable(isEditable)
                        setText(text)
                        subscribeEvent(ContentChangeEvent::class.java) { _, _ ->
                            if (!suppressChangeCallback) {
                                latestOnTextChange(this.text.toString())
                            }
                        }
                        editorRef = this
                    }
                },
                update = { ed ->
                    if (ed.editable != editable) ed.editable = editable
                },
                onRelease = { ed ->
                    runCatching { ed.release() }
                    if (editorRef == ed) editorRef = null
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
internal fun EditorFindBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    placeholder: String = "在文本中搜索…",
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier
                .weight(1f)
                .height(36.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            maxLines = 1,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "清空", modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
        IconButton(onClick = onPrevious, enabled = query.isNotEmpty(), modifier = Modifier.size(34.dp)) {
            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "上一个", modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onNext, enabled = query.isNotEmpty(), modifier = Modifier.size(34.dp)) {
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "下一个", modifier = Modifier.size(18.dp))
        }
    }
}

/**
 * 纯 Compose 带行号与查找定位的多行输入控件（保留 `OutlinedTextField` 语义以兼容 Compose 测试与轻量对话框）。
 */
@Composable
internal fun NumberedSearchableComposeField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    minLines: Int = 4,
    maxLines: Int = 10,
    findPlaceholder: String = "在文本中搜索…",
) {
    var findQuery by remember { mutableStateOf("") }
    var selection by remember { mutableStateOf(TextRange(value.length)) }
    var lastMatchOffset by remember { mutableIntStateOf(-1) }

    fun jumpMatch(forward: Boolean) {
        if (findQuery.isEmpty() || value.isEmpty()) return
        val start = if (forward) (lastMatchOffset + 1).coerceAtMost(value.length) else (lastMatchOffset - 1).coerceAtLeast(0)
        val found = if (forward) {
            value.indexOf(findQuery, startIndex = start, ignoreCase = true)
                .takeIf { it >= 0 } ?: value.indexOf(findQuery, startIndex = 0, ignoreCase = true)
        } else {
            value.lastIndexOf(findQuery, startIndex = start, ignoreCase = true)
                .takeIf { it >= 0 } ?: value.lastIndexOf(findQuery, startIndex = value.lastIndex, ignoreCase = true)
        }
        if (found >= 0) {
            lastMatchOffset = found
            selection = TextRange(found, found + findQuery.length)
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        EditorFindBar(
            query = findQuery,
            onQueryChange = { q ->
                findQuery = q
                lastMatchOffset = -1
                if (q.isNotEmpty()) jumpMatch(forward = true)
            },
            onPrevious = { jumpMatch(forward = false) },
            onNext = { jumpMatch(forward = true) },
            placeholder = findPlaceholder,
        )
        val lineCount = remember(value) { (value.count { it == '\n' } + 1).coerceAtLeast(minLines) }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(
                modifier = Modifier
                    .width(28.dp)
                    .padding(top = 14.dp),
                horizontalAlignment = Alignment.End,
            ) {
                for (ln in 1..lineCount.coerceAtMost(maxLines + 20)) {
                    Text(
                        text = ln.toString(),
                        fontSize = 11.sp,
                        lineHeight = 18.sp,
                        textAlign = TextAlign.End,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                }
            }
            OutlinedTextField(
                value = TextFieldValue(text = value, selection = selection.let {
                    TextRange(it.start.coerceIn(0, value.length), it.end.coerceIn(0, value.length))
                }),
                onValueChange = { tfv ->
                    selection = tfv.selection
                    if (tfv.text != value) onValueChange(tfv.text)
                },
                label = label,
                placeholder = placeholder,
                textStyle = TextStyle(
                    fontFamily = com.kingzcheung.xime.ui.keyboard.AppFonts.codeFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                ),
                minLines = minLines,
                maxLines = maxLines,
                modifier = Modifier.weight(1f).then(fieldModifier),
            )
        }
    }
}
