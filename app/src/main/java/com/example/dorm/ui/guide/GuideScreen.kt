package com.example.dorm.ui.guide

import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.dorm.R
import com.example.dorm.ui.common.*
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

const val GUIDE_STEP_COUNT = 6
private data class Step(
    val id: Int,
    val title: String,
    val description: String
)

@Composable
private fun guideSteps() = listOf(
    Step(
        1,
        tr("Collect room key at the porter's desk", "Weź klucz do pokoju z portierni"),
        tr(
            "The porter’s desk is always on the ground floor, ask the security guard politely.",
            "Portier jest zawsze na pierwszym piętrze, zapytaj grzecznie ochroniarza."
        )
    ),
    Step(
        2,
        tr("Check your room together with administration", "Sprawdź swój pokój razem z administracjej"),
        tr(
            "Check the cleanliness, furniture and condition of your room. Report damage or missing equipment to the administration.",
            "Sprawdź czystość, meble i stan pokoju. Zgłoś uszkodzenia lub braki z administracjej."
        )
    ),
    Step(
        3,
        tr("Join your dormitory community", "Dołącz do społeczności akademika"),
        tr(
            "Join the Facebook group for your dormitory to meet other residents and stay informed.",
            "Dołącz do grupy akademika na Facebooku, aby poznać mieszkańców i być na bieżąco."
        )
    ),
    Step(
        4,
        tr("Explore shared facilities", "Poznaj wspólne pomieszczenia"),
        tr(
            "Find the kitchen, toilets and showers. Learn how to use and leave shared facilities clean.",
            "Znajdź kuchnię, toalety i prysznice. Dbaj o czystość wspólnych pomieszczeń."
        )
    ),
    Step(
        5,
        tr("Book your first laundry slot", "Zarezerwuj pierwsze pranie"),
        tr(
            "Visit the laundry section and learn how to reserve a washing machine.",
            "Otwórz sekcję pralni i dowiedz się, jak zarezerwować pralkę."
        )
    ),
    Step(
        6,
        tr("Read dormitory regulations", "Przeczytaj regulamin akademika"),
        tr(
            "Read the official regulations and familiarise yourself with your responsibilities as a resident.",
            "Przeczytaj oficjalny regulamin i poznaj obowiązki mieszkańca."
        )
    )
)

// facebook links
private val facebookLinks = mapOf(
    "1" to "https://www.facebook.com/p/Osiedle-Akademickie-Politechniki-%C5%81%C3%B3dzkiej-100054354078338/",
    "6" to "https://www.facebook.com/groups/299789660053234",
    "8" to "https://www.facebook.com/groups/zwartek/?ref=share&rdid=fEnRjEX41KEV2BxC&share_url=https%3A%2F%2Fwww.facebook.com%2Fshare%2Fg%2F1HJgFec7Jq%2F#"
)

private val regulationLinks = mapOf(
    "1" to "https://www.facebook.com/p/Osiedle-Akademickie-Politechniki-%C5%81%C3%B3dzkiej-100054354078338/",
    "6" to "https://www.facebook.com/groups/299789660053234",
    "8" to "https://www.facebook.com/groups/zwartek/?ref=share&rdid=fEnRjEX41KEV2BxC&share_url=https%3A%2F%2Fwww.facebook.com%2Fshare%2Fg%2F1HJgFec7Jq%2F#"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuideScreen(
    dorm: String,
    completed: Set<Int>,
    onToggle: (Int) -> Unit,
    onLaundry: () -> Unit,
    onBack: () -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(1) }

    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val missingLink = tr(
        "Link is not provided.",
        "Link jest tymczasowo niedostępny."
    )

    val noBrowser = tr(
        "No browser is available on this device.",
        "Na urządzeniu nie ma dostępnej przeglądarki."
    )

    val deniedLink = tr(
        "Opening this link was denied.",
        "Nie można otworzyć tego linku."
    )

    fun message(text: String) {
        scope.launch {
            snackbar.showSnackbar(text)
        }
    }

    fun openLink(url: String?) {
        if (url.isNullOrBlank()) {
            message(missingLink)
            return
        }

        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url))
            )
        } catch (_: ActivityNotFoundException) {
            message(noBrowser)
        } catch (_: SecurityException) {
            message(deniedLink)
        }
    }

    val progress = completed.size.toFloat() / GUIDE_STEP_COUNT
    val percentage = (progress * 100).roundToInt()

    Scaffold(
        topBar = {
            CompactHeader(
                tr("Resident guide", "Poradnik"),
                onBack = onBack
            )
        },
        snackbarHost = {
            SnackbarHost(snackbar)
        }
    ) { pad ->

        Column(
            modifier = Modifier
                .padding(pad)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // Progress card
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        tr(
                            "Your first days",
                            "Twoje pierwsze dni"
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        tr(
                            "Welcome to DS $dorm!",
                            "Witaj w DS $dorm!"
                        )
                    )

                    Text(
                        tr(
                            "${completed.size} of $GUIDE_STEP_COUNT steps completed · $percentage%",
                            "Ukończono ${completed.size} z $GUIDE_STEP_COUNT kroków · $percentage%"
                        )
                    )

                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.onPrimary,
                        trackColor = MaterialTheme.colorScheme
                            .onPrimary.copy(alpha = 0.3f)
                    )
                }
            }

            // Guide steps
            guideSteps().forEach { step ->

                ElevatedCard(
                    modifier = Modifier.fillMaxWidth()
                ) {

                    // Step header
                    TextButton(
                        onClick = {
                            expanded = if (expanded == step.id) {
                                0
                            } else {
                                step.id
                            }
                        },
                        shape = CardDefaults.elevatedShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                if (step.id in completed) {
                                    "✓"
                                } else {
                                    "${step.id}."
                                },
                                style = MaterialTheme.typography.titleLarge
                            )

                            Spacer(Modifier.width(12.dp))

                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    step.title,
                                    style = MaterialTheme.typography.titleMedium
                                )

                                Text(
                                    if (step.id in completed) {
                                        tr("Completed", "Ukończono")
                                    } else {
                                        tr("Not completed", "Nieukończono")
                                    },
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }

                            Text(
                                if (expanded == step.id) "−" else "+"
                            )
                        }
                    }

                    // Expanded step content
                    AnimatedVisibility(
                        visible = expanded == step.id,
                        enter = expandVertically(
                            animationSpec = tween(250)
                        ) + fadeIn(
                            animationSpec = tween(200)
                        ),
                        exit = shrinkVertically(
                            animationSpec = tween(250)
                        ) + fadeOut(
                            animationSpec = tween(200)
                        )
                    ) {

                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {

                            // Step photographs
                            StepIllustration(step.id)

                            // Step description
                            Text(
                                text = step.description,
                                style = MaterialTheme.typography.bodyMedium
                            )

                            // Additional actions
                            when (step.id) {

                                2 -> {
                                    Text(
                                        tr(
                                            "If you discover a problem, visit your dormitory administration or reception.",
                                            "W razie problemów zgłoś się do administracji lub recepcji akademika."
                                        ),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }

                                3 -> {
                                    OutlinedButton(
                                        onClick = {
                                            openLink(facebookLinks[dorm])
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            tr(
                                                "Open DS $dorm Facebook group",
                                                "Otwórz grupę DS $dorm na Facebooku"
                                            )
                                        )
                                    }
                                }

                                5 -> {
                                    OutlinedButton(
                                        onClick = onLaundry,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            tr(
                                                "Go to laundry",
                                                "Przejdź do pralni"
                                            )
                                        )
                                    }
                                }

                                6 -> {
                                    OutlinedButton(
                                        onClick = {
                                            openLink(regulationLinks[dorm])
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            tr(
                                                "Read regulations",
                                                "Przeczytaj regulamin"
                                            )
                                        )
                                    }
                                }
                            }

                            // Complete step button
                            Button(
                                onClick = {
                                    onToggle(step.id)

                                    if (step.id !in completed) {
                                        expanded = (step.id + 1)
                                            .takeIf { it <= GUIDE_STEP_COUNT } ?: 0
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    if (step.id in completed) {
                                        tr(
                                            "Mark as incomplete",
                                            "Oznacz jako nieukończone"
                                        )
                                    } else {
                                        tr(
                                            "Mark as completed",
                                            "Oznacz jako ukończone"
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Final message
            if (completed.size == GUIDE_STEP_COUNT) {
                Text(
                    tr(
                        "Enjoy your stay!",
                        "Miłego pobytu!"
                    ),
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }
    }
}

// Photographs for each guide step
@Composable
private fun StepIllustration(id: Int) {

    when (id) {
        1 -> {
            GuideImage(
                imageId = R.drawable.porter,
                description = tr(
                    "Porter desk",
                    "Portjernia"
                )
            )
        }

        2 -> {
            GuideImage(
                imageId = R.drawable.room,
                description = tr(
                    "Dormitory room",
                    "Pokój w akademiku"
                )
            )
        }

        3 -> {
            GuideImage(
                imageId = R.drawable.facebook,
                description = tr(
                    "Facebook community",
                    "Społeczność na Facebooku"
                ),
                height = 120.dp,
                width = 100.dp
            )
        }

        4 -> {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                GuideImage(
                    imageId = R.drawable.kitchen,
                    description = tr(
                        "Shared kitchen",
                        "Wspólna kuchnia"
                    ),
                    height = 150.dp
                )

                GuideImage(
                    imageId = R.drawable.bathroom,
                    description = tr(
                        "Shared bathroom",
                        "Wspólna łazienka"
                    ),
                    height = 150.dp
                )
            }
        }

        5 -> {
            GuideImage(
                imageId = R.drawable.laundry,
                description = tr(
                    "Laundry room",
                    "Pralnia"
                )
            )
        }

        6 -> {
            GuideImage(
                imageId = R.drawable.regulations,
                description = tr(
                    "Dormitory regulations",
                    "Regulamin akademika"
                )
            )
        }
    }
}

// Photograph component
@Composable
private fun GuideImage(
    imageId: Int,
    description: String,
    height: androidx.compose.ui.unit.Dp = 190.dp,
    width: androidx.compose.ui.unit.Dp = 100.dp
) {
    Image(
        painter = painterResource(id = imageId),
        contentDescription = description,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .width(width)
            .clip(RoundedCornerShape(14.dp))
    )
}
