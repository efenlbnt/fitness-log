package com.efenlbnt.fitnesslog.ui.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.RecordType
import com.efenlbnt.fitnesslog.ui.components.currentLocale
import com.efenlbnt.fitnesslog.ui.components.formatRecordValue
import com.efenlbnt.fitnesslog.ui.components.formatSkeleton
import com.efenlbnt.fitnesslog.ui.components.kgText
import com.efenlbnt.fitnesslog.ui.records.labelRes

/** All-time records of the selected exercise: value and date per [RecordType]. */
@Composable
internal fun RecordsSection(records: ExerciseRecords) {
    SectionCard(title = stringResource(R.string.progress_records_title), subtitle = null) {
        val locale = currentLocale()
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RecordType.entries.forEach { type ->
                val record = records[type]
                StatText(
                    label = stringResource(type.labelRes()),
                    value = kgText(formatRecordValue(type, record.valueKg, locale)),
                    modifier = Modifier.weight(1f),
                    date = formatSkeleton(record.date, "yMMMd", locale),
                )
            }
        }
    }
}
