package lingue.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import lingue.core.Direction
import lingue.core.StudyCard
import lingue.core.Word
import lingue.data.WordRepository
import java.time.Instant

@Composable
fun WordsScreen(words: WordRepository, onChanged: () -> Unit) {
    var items by remember { mutableStateOf(words.all()) }
    var cards by remember { mutableStateOf(words.allCards().groupBy { it.word.id }) }
    var term by remember { mutableStateOf("") }
    var translation by remember { mutableStateOf("") }
    var example by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    fun refresh() {
        items = words.all()
        cards = words.allCards().groupBy { it.word.id }
        onChanged()
    }

    fun submit() {
        if (term.isBlank() || translation.isBlank()) return
        try {
            words.add(term, translation, example)
            term = ""
            translation = ""
            example = ""
            error = null
            refresh()
        } catch (failure: Exception) {
            // The unique index on `term` is the expected failure here.
            error = "Слово «${term.trim()}» уже есть в списке"
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(28.dp)) {
        Text(
            text = "Новое слово",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth().onPreviewKeyEvent { event ->
                val submits = event.type == KeyEventType.KeyDown && event.key == Key.Enter
                if (submits) submit()
                submits
            },
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = term,
                onValueChange = { term = it },
                label = { Text("English") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = translation,
                onValueChange = { translation = it },
                label = { Text("Перевод") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = example,
                onValueChange = { example = it },
                label = { Text("Пример (необязательно)") },
                singleLine = true,
                modifier = Modifier.weight(1.2f),
            )
            Button(onClick = ::submit, enabled = term.isNotBlank() && translation.isNotBlank()) {
                Text("Добавить")
            }
        }

        if (error != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = error!!,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Spacer(Modifier.height(12.dp))
        Text(
            text = "Каждое слово даёт две карточки — узнавание и производство. " +
                "Равноправные варианты разделяйте косой чертой: lift / elevator",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(22.dp))
        HorizontalDivider()
        Spacer(Modifier.height(16.dp))

        val shown = filterWords(items, query)
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Поиск") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(16.dp))
            Text(
                text = if (query.isBlank()) {
                    "${formatCount(items.size, "слово", "слова", "слов")} · " +
                        formatCount(items.size * 2, "карточка", "карточки", "карточек")
                } else {
                    "найдено ${shown.size} из ${items.size}"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(12.dp))

        // One container for the whole list, so a selection can run across rows
        // and be copied in one go — on release, as elsewhere on X11.
        SelectionContainer(modifier = Modifier.copySelectionOnRelease()) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(shown, key = { it.id }) { word ->
                    WordRow(word, cards[word.id].orEmpty()) {
                        words.delete(word.id)
                        refresh()
                    }
                }
            }
        }
    }
}

@Composable
private fun WordRow(word: Word, cards: List<StudyCard>, onDelete: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${word.term} — ${word.translation}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                val example = word.example
                if (example != null) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = example,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                // Scheduling details and the button are not part of the word: kept
                // out of the selection so a copied range is just the words.
                DisableSelection {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = status(cards),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            DisableSelection {
                TextButton(onClick = onDelete) { Text("Удалить") }
            }
        }
    }
}

/**
 * The words whose term or translation contains [query], ignoring case.
 *
 * ё and е count as one letter: Russian is usually typed without ё, while a
 * stored translation may carry it. The example is left out — a word should turn
 * up for what it is, not for a sentence it happens to appear in.
 */
internal fun filterWords(words: List<Word>, query: String): List<Word> {
    val needle = searchable(query.trim())
    if (needle.isEmpty()) return words
    return words.filter { needle in searchable(it.term) || needle in searchable(it.translation) }
}

private fun searchable(text: String): String = text.lowercase().replace('ё', 'е')

/**
 * One line summarising both directions.
 *
 * A word nobody has answered yet gets a single label instead of two identical
 * "due in under a minute" readings: its cards are due because they were created
 * in the past, which says nothing about the word.
 */
internal fun status(cards: List<StudyCard>): String {
    if (cards.isEmpty()) return ""
    if (cards.all { it.reviews == 0 }) return "новое, ещё не изучалось"

    val now = Instant.now()
    return cards.sortedBy { it.direction.ordinal }.joinToString("   ·   ") { describe(it, now) }
}

/** "узнавание: через 3 дня, ошибок 1" — the two directions progress separately. */
private fun describe(card: StudyCard, now: Instant): String = buildString {
    append(directionLabel(card.direction))
    append(": ")
    when {
        card.reviews == 0 -> append("не начато")
        // Already waiting in the queue — a countdown to a moment in the past is
        // not a status.
        card.isDue(now) -> append("готово к показу")
        else -> append(formatNextDue(now, card.due))
    }
    if (card.reviews > 0) append(", повторений ${card.reviews}")
    if (card.lapses > 0) append(", ошибок ${card.lapses}")
}

private fun directionLabel(direction: Direction): String = when (direction) {
    Direction.RECOGNITION -> "узнавание"
    Direction.PRODUCTION -> "производство"
}
