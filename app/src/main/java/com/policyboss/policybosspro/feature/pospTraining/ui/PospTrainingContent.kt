package com.policyboss.policybosspro.feature.pospTraining.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingBlock
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingCell
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingText
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.bodyMediumNormal
import com.policyboss.policybosspro.ui.theme.labelMediumSemiBold
import com.policyboss.policybosspro.ui.theme.titleMediumBold

/** "No.", "12": a column with only this much text is narrow. */
private const val SHORT_TEXT = 4

/** The text, pictures and tables of one training page. */
@Composable
internal fun PospTrainingContent(blocks: List<PospTrainingBlock>, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        blocks.forEach { block ->
            when (block) {
                is PospTrainingBlock.Heading -> Text(
                    text = block.text,
                    style = MaterialTheme.typography.titleMediumBold,
                    color = AppColors.TextPrimary,
                    modifier = Modifier.padding(top = 4.dp).semantics { heading() }
                )
                is PospTrainingBlock.Paragraph -> BodyText(block.text)
                is PospTrainingBlock.Bullet -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = block.marker,
                        style = MaterialTheme.typography.labelMediumSemiBold,
                        color = AppColors.PrimaryBlue,
                        modifier = Modifier.widthIn(min = 16.dp)
                    )
                    BodyText(block.text, Modifier.weight(1f))
                }
                is PospTrainingBlock.Image -> PagePicture(block.url)
                is PospTrainingBlock.Table -> PageTable(block.rows)
            }
        }
    }
}

@Composable
private fun BodyText(text: List<PospTrainingText>, modifier: Modifier = Modifier) {
    Text(
        text = remember(text) { text.styled() },
        style = MaterialTheme.typography.bodyMediumNormal,
        color = AppColors.TextSecondaryDark,
        modifier = modifier
    )
}

private fun List<PospTrainingText>.styled(): AnnotatedString = buildAnnotatedString {
    forEach { part ->
        withStyle(
            SpanStyle(
                fontWeight = if (part.isBold) FontWeight.SemiBold else null,
                fontStyle = if (part.isItalic) FontStyle.Italic else null,
                textDecoration = if (part.isUnderlined) TextDecoration.Underline else null
            )
        ) { append(part.text) }
    }
}

/** Takes no space when the server has no such picture. */
@Composable
private fun PagePicture(url: String) {
    var isMissing by remember(url) { mutableStateOf(false) }
    if (isMissing) return
    AsyncImage(
        model = url,
        // The course gives its pictures no description
        contentDescription = null,
        contentScale = ContentScale.Fit,
        onError = { isMissing = true },
        modifier = Modifier.fillMaxWidth().height(180.dp)
    )
}

/** Number columns stay narrow and empty ones are left out. Up to two others share the width; more scroll sideways. */
@Composable
private fun PageTable(rows: List<List<PospTrainingCell>>) {
    // Column position to its longest text
    val columns = remember(rows) {
        (0 until rows.maxOf { it.size })
            .map { column -> column to rows.maxOf { it.getOrNull(column)?.text?.length ?: 0 } }
            .filter { (_, longest) -> longest > 0 }
    }
    val shape = RoundedCornerShape(12.dp)
    val fits = columns.count { (_, longest) -> longest > SHORT_TEXT } in 1..2
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, AppColors.BorderSecondary, shape)
            .then(if (fits) Modifier else Modifier.horizontalScroll(rememberScrollState()))
    ) {
        rows.forEachIndexed { index, row ->
            val isHeader = row.all { it.isHeader }
            Row(
                modifier = Modifier
                    .then(if (fits) Modifier.fillMaxWidth() else Modifier)
                    .height(IntrinsicSize.Min)
                    .background(if (isHeader) AppColors.BlueTintBackground else if (index % 2 == 1) AppColors.PospExamPage else AppColors.Surface),
                verticalAlignment = Alignment.CenterVertically
            ) {
                columns.forEach { (column, longest) ->
                    val cell = row.getOrNull(column)
                    Text(
                        text = cell?.text.orEmpty(),
                        style = if (cell?.isHeader == true) MaterialTheme.typography.labelMediumSemiBold else MaterialTheme.typography.bodyMediumNormal,
                        color = if (cell?.isHeader == true) AppColors.TextPrimary else AppColors.TextSecondaryDark,
                        modifier = when {
                            longest <= SHORT_TEXT -> Modifier.width(56.dp)
                            fits -> Modifier.weight(1f)
                            else -> Modifier.width(150.dp)
                        }
                            .fillMaxHeight()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}
