package com.spiderstudio.amrplayer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun PlaylistsScreen(
    playlists: List<Playlist>,
    onOpen: (String) -> Unit,
    onCreate: (String) -> Unit,
    onRename: (Long, String) -> Unit,
    onDelete: (Long) -> Unit,
) {
    var creating by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<Playlist?>(null) }
    var deleting by remember { mutableStateOf<Playlist?>(null) }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(14.dp))
        Text("AmrPlayer", color = C.Teal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text("القوائم", color = C.Text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        TextButton(onClick = { creating = true }, modifier = Modifier.height(48.dp)) { Text("+ قائمة جديدة", color = C.Teal) }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
            item { ListRow("المضافة حديثاً", "آخر 100 أغنية", { onOpen("recent") }) }
            item { ListRow("الأكثر تشغيلاً", "حسب استماعك", { onOpen("top") }) }
            items(playlists, key = { it.id }) { p ->
                ListRow(p.name, "${p.count} أغنية", { onOpen("p:${p.id}") }) {
                    var menu by remember { mutableStateOf(false) }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(AppIcons.More, "خيارات", tint = C.Muted) }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text("إعادة تسمية") }, onClick = { menu = false; renaming = p })
                            DropdownMenuItem(text = { Text("حذف القائمة") }, onClick = { menu = false; deleting = p })
                        }
                    }
                }
            }
        }
    }

    if (creating) NameDialog("قائمة جديدة", "", { creating = false }) { creating = false; onCreate(it) }
    renaming?.let { p -> NameDialog("إعادة تسمية", p.name, { renaming = null }) { renaming = null; onRename(p.id, it) } }
    deleting?.let { p ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("حذف القائمة؟") },
            text = { Text("${p.name} (الأغاني نفسها بتضل على الجهاز)") },
            confirmButton = { TextButton(onClick = { deleting = null; onDelete(p.id) }) { Text("حذف", color = C.Red) } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("إلغاء") } },
        )
    }
}

@Composable
private fun ListRow(title: String, subtitle: String, onClick: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Surface(
        color = C.Card,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, C.Border),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick),
    ) {
        Row(Modifier.heightIn(min = 64.dp).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(AppIcons.Lists, null, tint = C.Teal)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = C.Text, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = C.Muted, fontSize = 12.sp)
            }
            trailing()
        }
    }
}

@Composable
fun NameDialog(title: String, initial: String, onDismiss: () -> Unit, onDone: (String) -> Unit) {
    var name by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, placeholder = { Text("اسم القائمة") }) },
        confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = { onDone(name.trim()) }) { Text("حفظ") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
    )
}

@Composable
fun AddToPlaylistDialog(playlists: List<Playlist>, onDismiss: () -> Unit, onPick: (Long) -> Unit, onCreate: (String) -> Unit) {
    var creating by remember { mutableStateOf(false) }
    if (creating) {
        NameDialog("قائمة جديدة", "", onDismiss, onCreate)
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("أضف إلى قائمة") },
        text = {
            LazyColumn(Modifier.heightIn(max = 320.dp)) {
                items(playlists, key = { it.id }) { p ->
                    TextButton(onClick = { onPick(p.id) }, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text(p.name) }
                }
            }
        },
        confirmButton = { TextButton(onClick = { creating = true }) { Text("+ قائمة جديدة") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
    )
}
