package com.plumi.translator

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Plum = Color(0xFF6E3B79)
private val DeepPlum = Color(0xFF211426)
private val Violet = Color(0xFFAA83BD)
private val Leaf = Color(0xFFA8C66C)
private val SoftText = Color(0xFFEDE5F0)

class MainActivity : ComponentActivity() {
    // Aplica el idioma de interfaz que eligió la persona.
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PlumiApp() }
    }
}

@Composable
private fun PlumiApp() {
    val context = LocalContext.current
    var source by remember { mutableStateOf(Prefs.source(context)) }
    var target by remember { mutableStateOf(Prefs.target(context)) }
    var uiLang by remember { mutableStateOf(Prefs.uiLang(context)) }
    var wifiOnly by remember { mutableStateOf(Prefs.wifiOnly(context)) }
    var status by remember { mutableStateOf(context.getString(R.string.status_ready)) }

    val manager = context.getSystemService(MediaProjectionManager::class.java)

    val capture = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val data = r.data
        if (r.resultCode == Activity.RESULT_OK && data != null) {
            context.startForegroundService(
                Intent(context, CaptureService::class.java)
                    .putExtra(CaptureService.CODE, r.resultCode)
                    .putExtra(CaptureService.DATA, data)
                    .putExtra(CaptureService.SOURCE, source)
                    .putExtra(CaptureService.TARGET, target)
                    .putExtra(CaptureService.WIFI, wifiOnly)
            )
            status = context.getString(R.string.status_active)
        } else status = context.getString(R.string.status_denied)
    }
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        capture.launch(manager.createScreenCaptureIntent())
    }

    fun activate() {
        if (!Settings.canDrawOverlays(context)) {
            status = context.getString(R.string.status_overlay)
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
            )
        } else if (Build.VERSION.SDK_INT >= 33) {
            notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else capture.launch(manager.createScreenCaptureIntent())
    }

    val versionName = remember {
        try { context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "" } catch (e: Exception) { "" }
    }
    val donateUrl = remember { context.getString(R.string.donate_url).trim() }
    val sourceOptions = listOf(Lang(PlumiEngine.AUTO, stringResource(R.string.auto_detect))) + Languages.sources

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Violet,
            secondary = Leaf,
            background = DeepPlum,
            surface = Color(0xFF302238),
            onBackground = SoftText,
            onSurface = SoftText
        )
    ) {
        Surface(Modifier.fillMaxSize(), color = DeepPlum) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("PLUMI", color = Violet, fontSize = 34.sp, fontWeight = FontWeight.Black)
                        Text("Read everything. Understand everything.", color = Leaf, fontSize = 12.sp)
                    }
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Leaf, modifier = Modifier.size(38.dp))
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF382642)),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.card_title), fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.card_desc), color = SoftText.copy(alpha = 0.78f))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Tag(stringResource(R.string.tag_noads))
                            Tag(stringResource(R.string.tag_nosub))
                            Tag(stringResource(R.string.tag_private))
                        }
                    }
                }

                SectionTitle(stringResource(R.string.sec_languages), Icons.Default.Language)
                LanguageDropdown(stringResource(R.string.lbl_ui), Languages.ui, uiLang) { code ->
                    if (code != uiLang) {
                        Prefs.setUiLang(context, code)
                        uiLang = code
                        // Se reinicia la pantalla para aplicar el idioma.
                        (context as? Activity)?.recreate()
                    }
                }
                LanguageDropdown(stringResource(R.string.lbl_source), sourceOptions, source) {
                    source = it
                    Prefs.setSource(context, it)
                }
                LanguageDropdown(stringResource(R.string.lbl_target), Languages.targets, target) {
                    target = it
                    Prefs.setTarget(context, it)
                }

                SectionTitle(stringResource(R.string.sec_reading), Icons.Default.Translate)
                SettingRow(
                    title = stringResource(R.string.wifi_title),
                    subtitle = stringResource(R.string.wifi_sub),
                    checked = wifiOnly,
                    onChecked = {
                        wifiOnly = it
                        Prefs.setWifiOnly(context, it)
                    }
                )
                var elite by remember { mutableStateOf(Prefs.elite(context)) }
                var novel by remember { mutableStateOf(Prefs.novel(context)) }
                var glossary by remember { mutableStateOf(Prefs.glossary(context)) }
                SettingRow(stringResource(R.string.elite_title), stringResource(R.string.elite_sub), elite) { elite = it; Prefs.setElite(context, it) }
                SettingRow(stringResource(R.string.novel_title), stringResource(R.string.novel_sub), novel) { novel = it; Prefs.setNovel(context, it) }
                androidx.compose.material3.OutlinedTextField(value = glossary, onValueChange = { glossary = it; Prefs.setGlossary(context, it) }, label = { Text(stringResource(R.string.glossary_label)) }, modifier = Modifier.fillMaxWidth())
                GalleryTest(source, target, wifiOnly)

                SectionTitle(stringResource(R.string.sec_appearance), Icons.Default.Palette)
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF302238))) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.palette_title), fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Swatch(DeepPlum, stringResource(R.string.sw_plum))
                            Swatch(Plum, stringResource(R.string.sw_purple))
                            Swatch(Leaf, stringResource(R.string.sw_green))
                            Swatch(Violet, stringResource(R.string.sw_lavender))
                        }
                    }
                }

                Button(
                    onClick = { activate() },
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Leaf, contentColor = DeepPlum),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(stringResource(R.string.btn_activate), fontWeight = FontWeight.Black)
                }
                Text(status, color = Leaf, fontSize = 12.sp)
                OutlinedButton(
                    onClick = {
                        context.stopService(Intent(context, CaptureService::class.java))
                        status = context.getString(R.string.status_stopped)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.btn_stop)) }
                // Apoyo voluntario: solo aparece si hay un enlace https en donate.xml.
                if (donateUrl.startsWith("https://")) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF302238)),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.donate_title), fontWeight = FontWeight.SemiBold)
                            Text(stringResource(R.string.donate_text), color = SoftText.copy(alpha = 0.7f), fontSize = 12.sp)
                            OutlinedButton(
                                onClick = {
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(donateUrl)))
                                    } catch (e: Exception) { /* sin navegador disponible */ }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            ) { Text(stringResource(R.string.donate_button), color = Leaf) }
                        }
                    }
                }
                Text(
                    stringResource(R.string.version_line, versionName),
                    color = SoftText.copy(alpha = 0.55f),
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun Tag(text: String) {
    Surface(color = Color(0xFF4B3655), shape = RoundedCornerShape(50)) {
        Text(text, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp), color = Leaf, fontSize = 10.sp)
    }
}

@Composable
private fun SectionTitle(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, contentDescription = null, tint = Leaf)
        Text(text, color = Violet, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}

@Composable
private fun LanguageDropdown(label: String, options: List<Lang>, selected: String, onSelected: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val shown = options.firstOrNull { it.code == selected }?.name ?: selected
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, color = SoftText.copy(alpha = 0.7f), fontSize = 13.sp)
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = SoftText)
            ) {
                Text(shown, modifier = Modifier.weight(1f))
                Text("⌄", color = Leaf)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { option ->
                    DropdownMenuItem(text = { Text(option.name) }, onClick = {
                        onSelected(option.code)
                        expanded = false
                    })
                }
            }
        }
    }
}

@Composable
private fun SettingRow(title: String, subtitle: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Color(0xFF302238), RoundedCornerShape(16.dp)).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = SoftText.copy(alpha = 0.65f), fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onChecked, colors = SwitchDefaults.colors(checkedThumbColor = DeepPlum, checkedTrackColor = Leaf))
    }
}

@Composable
private fun Swatch(color: Color, name: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(34.dp).background(color, RoundedCornerShape(10.dp)))
        Text(name, fontSize = 9.sp, color = SoftText.copy(alpha = 0.7f))
    }
}
