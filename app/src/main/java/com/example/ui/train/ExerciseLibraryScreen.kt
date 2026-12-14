package com.example.ui.train

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AnatomicalMuscle
import com.example.data.CuratedExercise
import com.example.data.TrainCatalog36
import com.example.data.TrainMuscleFilter
import com.example.ui.components.LumaBentoCard
import com.example.ui.theme.VeeryaTheme

private data class AnimationPreviewSelection(
    val exerciseId: String,
    val displayName: String,
    val primaryMuscle: AnatomicalMuscle
)

/**
 * Searchable offline Exercise Library atlas with variation-matched animations.
 * Strictly bound to VeeryaTheme.colors, MaterialTheme.typography, and LumaBentoCard glass optics.
 */
@Composable
fun ExerciseLibraryScreen(
    onQuickTrainExercise: (CuratedExercise) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val vc = VeeryaTheme.colors

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(TrainMuscleFilter.ALL) }
    var previewAnimation by remember { mutableStateOf<AnimationPreviewSelection?>(null) }

    val filteredExercises = remember(searchQuery, selectedFilter) {
        val base = TrainCatalog36.forFilter(selectedFilter)
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            base
        } else {
            base.filter { ex ->
                ex.name.lowercase().contains(q) ||
                    ex.primaryMuscle.label.lowercase().contains(q) ||
                    ex.equipment.lowercase().contains(q) ||
                    ex.variations.any { it.lowercase().contains(q) }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("exercise_library_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to Train Hub",
                    tint = vc.foreground
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Exercise Library",
                    style = MaterialTheme.typography.headlineSmall,
                    color = vc.foreground,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${filteredExercises.size} movements · Offline atlas with animations",
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.muted
                )
            }
        }

        // Search input
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
                Text(
                    "Search movement, muscle, or variation",
                    style = MaterialTheme.typography.bodyMedium,
                    color = vc.muted
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search exercises",
                    tint = vc.muted
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = vc.muted
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = vc.accent,
                unfocusedBorderColor = vc.border,
                focusedTextColor = vc.foreground,
                unfocusedTextColor = vc.foreground,
                focusedContainerColor = vc.surfaceGlass,
                unfocusedContainerColor = vc.surfaceGlass,
                cursorColor = vc.accent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("exercise_library_search_input")
        )

        // Muscle Filter Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TrainMuscleFilter.entries.forEach { filter ->
                val active = selectedFilter == filter
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (active) vc.accent else vc.surfaceGlass,
                    border = BorderStroke(1.dp, if (active) vc.accent else vc.border),
                    modifier = Modifier
                        .height(42.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { selectedFilter = filter }
                        .testTag("library_filter_${filter.name.lowercase()}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) vc.onAccent else vc.foreground,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Exercise Atlas List
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 20.dp)
        ) {
            items(filteredExercises, key = { it.id }) { exercise ->
                LumaBentoCard(
                    cornerRadius = vc.cardCornerRadius,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("library_exercise_${exercise.id}")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = exercise.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = vc.foreground,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${exercise.primaryMuscle.label} · ${exercise.equipment} · ${exercise.defaultSets}×${exercise.repRangeLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = vc.muted
                                )
                            }
                        }

                        // Concise execution summary (1-2 lines)
                        val summaryCue = exercise.formCues.firstOrNull().orEmpty()
                        if (summaryCue.isNotEmpty()) {
                            Text(
                                text = summaryCue,
                                style = MaterialTheme.typography.bodySmall,
                                color = vc.muted,
                                lineHeight = 17.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Variation chips (tapping opens that exact variation's animation)
                        if (exercise.variations.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                exercise.variations.forEach { variant ->
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = vc.surfaceField.copy(alpha = if (vc.isDark) 0.72f else 0.85f),
                                        border = BorderStroke(1.dp, vc.border),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable {
                                                previewAnimation = AnimationPreviewSelection(
                                                    exerciseId = exercise.id,
                                                    displayName = variant,
                                                    primaryMuscle = exercise.primaryMuscle
                                                )
                                            }
                                    ) {
                                        Text(
                                            text = variant,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = vc.foreground,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Action Pills: Animation + Quick Train
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = vc.accentSoft,
                                border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        previewAnimation = AnimationPreviewSelection(
                                            exerciseId = exercise.id,
                                            displayName = exercise.name,
                                            primaryMuscle = exercise.primaryMuscle
                                        )
                                    }
                                    .testTag("library_animate_${exercise.id}")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayCircleOutline,
                                        contentDescription = "Watch exercise animation",
                                        tint = vc.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Animation",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = vc.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = vc.surfaceField.copy(alpha = if (vc.isDark) 0.72f else 0.85f),
                                border = BorderStroke(1.dp, vc.border),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onQuickTrainExercise(exercise) }
                                    .testTag("library_quick_train_${exercise.id}")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FitnessCenter,
                                        contentDescription = "Quick train exercise",
                                        tint = vc.foreground,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Quick Train",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = vc.foreground,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val preview = previewAnimation
    if (preview != null) {
        ExerciseAnimationSheet(
            exerciseId = preview.exerciseId,
            displayName = preview.displayName,
            primaryMuscle = preview.primaryMuscle,
            onDismiss = { previewAnimation = null }
        )
    }
}
