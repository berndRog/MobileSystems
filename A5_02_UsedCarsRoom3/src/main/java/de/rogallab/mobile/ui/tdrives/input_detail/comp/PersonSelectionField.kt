package de.rogallab.mobile.ui.tdrives.input_detail.comp

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import de.rogallab.mobile.R
import de.rogallab.mobile.domain.readmodels.PersonSelectItem
import java.util.Locale

// Die Personenauswahl durchsucht Vor- und Nachnamen.
//
// Die Ergebnisliste zeigt nur Text und bleibt dadurch
// bei der Auswahl von Verkäufer oder Fahrer kompakt.
@Composable
fun PersonSelectionField(
   people: List<PersonSelectItem>,
   selectedPersonId: String?,
   label: String,
   allowNone: Boolean,
   onPersonSelected: (String?) -> Unit,
   modifier: Modifier = Modifier,
) {
   val noneText = stringResource(R.string.person_selection_none)
   SelectionField(
      items = people,
      selectedId = selectedPersonId,
      label = label,
      openContentDescription = stringResource(R.string.person_selection_open),
      searchLabel = stringResource(R.string.person_selection_search),
      emptyResultText = stringResource(R.string.person_selection_no_results),
      noneText = if (allowNone) noneText else null,
      itemId = { person -> person.id },
      itemText = { person -> person.selectionName },
      // selectionName enthält Vor- und Nachnamen.
      matchesQuery = { person, normalizedQuery ->
         person.selectionName.lowercase(Locale.getDefault()).contains(normalizedQuery)
      },
      onSelected = onPersonSelected,
      modifier = modifier,
   )
}
