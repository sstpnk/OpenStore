package tech.stpnk.openstore.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import tech.stpnk.openstore.internal.isTelevision

fun Modifier.tvFocusOutline(): Modifier = composed {
    if (LocalContext.current.isTelevision()) {
        var focused by remember { mutableStateOf(false) }
        onFocusChanged { focused = it.hasFocus }
            .border(3.dp, if (focused) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(12.dp))
    } else {
        this
    }
}
