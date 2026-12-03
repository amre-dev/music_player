package com.spiderstudio.amrplayer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ───────────────────────── الصلاحية ─────────────────────────

@Composable
fun PermissionScreen(asked: Boolean, onAllow: () -> Unit, onSettings: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
        Surface(
            color = C.Card,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, C.Border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(AppIcons.MusicNote, null, tint = C.Teal, modifier = Modifier.size(44.dp))
                Text("خلّينا نوصل لمكتبتك الموسيقية", color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text(
                    "AmrPlayer بيقرأ ملفات الصوت الموجودة على جهازك فقط. ما بيرفع أي ملفات ولا بيحتاج إنترنت.",
                    color = C.Muted,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
                if (asked) {
                    Text(
                        "بدون هذا الإذن ما بنقدر نعرض أغانيك. فعّله من إعدادات التطبيق.",
                        color = C.Red,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                    )
                }
                Button(
                    onClick = onAllow,
                    colors = ButtonDefaults.buttonColors(containerColor = C.Teal, contentColor = C.OnTeal),
                    modifier = Modifier.height(48.dp),
                ) { Text("السماح بالوصول للموسيقى", fontWeight = FontWeight.Bold) }
                if (asked) {
                    OutlinedButton(onClick = onSettings, modifier = Modifier.height(48.dp)) {
                        Text("فتح إعدادات التطبيق", color = C.Text)
                    }
                }
            }
        }
    }
}
