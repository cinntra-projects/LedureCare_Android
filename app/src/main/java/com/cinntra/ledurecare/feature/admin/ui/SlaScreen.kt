package com.cinntra.ledurecare.feature.admin.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CurrencyRupee
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cinntra.ledurecare.R
import com.cinntra.ledurecare.core.ui.ConfirmDialog
import com.cinntra.ledurecare.core.ui.ErrorBox
import com.cinntra.ledurecare.core.ui.LoadingBox
import com.cinntra.ledurecare.core.ui.asMessage
import com.cinntra.ledurecare.core.ui.LedureTextField
import com.cinntra.ledurecare.core.ui.PrimaryButton
import com.cinntra.ledurecare.ui.theme.BpCodeBg
import com.cinntra.ledurecare.ui.theme.BpCodeText
import com.cinntra.ledurecare.ui.theme.FieldBg
import com.cinntra.ledurecare.ui.theme.FieldBorder
import com.cinntra.ledurecare.ui.theme.Green500
import com.cinntra.ledurecare.ui.theme.GreenMint
import com.cinntra.ledurecare.ui.theme.Placeholder
import com.cinntra.ledurecare.ui.theme.Ink
import com.cinntra.ledurecare.ui.theme.Muted
import com.cinntra.ledurecare.ui.theme.PageBg
import com.cinntra.ledurecare.ui.theme.PlanGreen

@Composable
fun SlaRoute(viewModel: SlaViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    state.message?.let { res ->
        val text = stringResource(res)
        LaunchedEffect(res) {
            Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
            viewModel.messageShown()
        }
    }
    state.saveError?.let { error ->
        val text = error.asMessage()
        LaunchedEffect(error) {
            Toast.makeText(context, text, Toast.LENGTH_LONG).show()
            viewModel.messageShown()
        }
    }
    SlaScreen(state, viewModel::change, viewModel::save, viewModel::load)
}

@Composable
fun SlaScreen(
    state: SlaUiState,
    onChange: (String, Int) -> Unit,
    onSave: () -> Unit,
    onRetry: () -> Unit = {},
) {
    Column(Modifier.fillMaxSize().background(PageBg)) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.sla_title), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                Text(stringResource(R.string.sla_subtitle), fontSize = 12.sp, color = Muted)
            }

            when {
                state.isLoading -> LoadingBox()
                state.error != null -> ErrorBox(state.error, onRetry)
                else -> state.stages.forEach { stage -> StageRow(stage) { days -> onChange(stage.key, days) } }
            }

            Surface(shape = RoundedCornerShape(12.dp), color = BpCodeBg.copy(alpha = 0.6f)) {
                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(16.dp), tint = BpCodeText)
                    Text(stringResource(R.string.sla_note), fontSize = 11.sp, color = Muted)
                }
            }
        }
        Box(Modifier.background(Color.White).padding(horizontal = 12.dp, vertical = 10.dp)) {
            var confirm by remember { mutableStateOf(false) }
            PrimaryButton(stringResource(R.string.sla_save), { confirm = true }, isLoading = state.isSaving, modifier = Modifier.height(52.dp))
            if (confirm) ConfirmDialog(onConfirm = { confirm = false; onSave() }, onDismiss = { confirm = false })
        }
    }
}

@Composable
internal fun SearchField(query: String, onQuery: (String) -> Unit, hint: String) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, FieldBorder),
    ) {
        Row(Modifier.padding(start = 14.dp, end = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp), tint = Muted)
            // A plain field: the rounded border around the whole bar is the only one.
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) Text(hint, fontSize = 14.sp, color = Placeholder)
                BasicTextField(
                    value = query,
                    onValueChange = onQuery,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 14.sp, color = Ink),
                    cursorBrush = SolidColor(Green500),
                )
            }
        }
    }
}

@Composable
private fun StageRow(stage: SlaStage, onDays: (Int) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, FieldBorder),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(GreenMint), contentAlignment = Alignment.Center) {
                Icon(stage.icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = PlanGreen)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "${stage.number}. ${stage.title?.let { stringResource(it) } ?: stage.label}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                )
                stage.owner?.let { Text(stringResource(it), fontSize = 11.sp, color = Muted) }
            }
            Stepper(stage.days, onDays)
        }
    }
}

/** A day count with minus and plus buttons. */
@Composable
private fun Stepper(days: Int, onChange: (Int) -> Unit) {
    Surface(shape = RoundedCornerShape(12.dp), color = FieldBg, border = BorderStroke(1.dp, FieldBorder)) {
        Row(Modifier.padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            StepButton(Icons.Filled.Remove, enabled = days > SLA_MIN_DAYS) { onChange(days - 1) }
            Column(Modifier.width(34.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(days.toString(), fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Ink, textAlign = TextAlign.Center)
            }
            StepButton(Icons.Filled.Add, enabled = days < SLA_MAX_DAYS) { onChange(days + 1) }
        }
    }
}

@Composable
private fun StepButton(icon: ImageVector, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = if (enabled) PlanGreen else Muted.copy(alpha = 0.4f))
    }
}

/** The icon of each stage, as on the web. */
internal fun slaIcon(key: String): ImageVector = when (key) {
    "coord" -> Icons.Outlined.Schedule
    "wh" -> Icons.Outlined.Inventory2
    "transit" -> Icons.Outlined.LocalShipping
    "admin_approval" -> Icons.Outlined.TaskAlt
    else -> Icons.Outlined.CurrencyRupee
}
