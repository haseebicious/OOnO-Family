package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.game.CardColor
import com.example.game.CardFace
import com.example.game.CardSide
import com.example.game.CardValue
import com.example.game.GameMode

@Composable
fun RulesDialog(
    initialMode: GameMode,
    onDismiss: () -> Unit
) {
    var tab by remember { mutableStateOf(initialMode) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 640.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "How to Play",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("rules_close_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close rules")
                    }
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = tab == GameMode.CLASSIC,
                        onClick = { tab = GameMode.CLASSIC },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("rules_tab_classic")
                    ) {
                        Text("Classic UNO")
                    }
                    SegmentedButton(
                        selected = tab == GameMode.FLIP,
                        onClick = { tab = GameMode.FLIP },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("rules_tab_flip")
                    ) {
                        Text("UNO Flip!")
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Match the top card's color or symbol. First player to play all their cards wins! Remember to tap UNO! when you are down to 1 card—or someone can Catch you for +2 cards!",
                        style = MaterialTheme.typography.bodyLarge
                    )

                    if (tab == GameMode.CLASSIC) {
                        RuleCardItem(
                            face = CardFace(CardColor.RED, CardValue.SKIP),
                            side = CardSide.LIGHT,
                            title = "Skip",
                            desc = "The next player misses their turn."
                        )
                        RuleCardItem(
                            face = CardFace(CardColor.BLUE, CardValue.REVERSE),
                            side = CardSide.LIGHT,
                            title = "Reverse",
                            desc = "Flips the play direction! With 2 players, it acts like a Skip."
                        )
                        RuleCardItem(
                            face = CardFace(CardColor.GREEN, CardValue.DRAW_TWO),
                            side = CardSide.LIGHT,
                            title = "Draw Two (+2)",
                            desc = "Next player draws 2 cards (or stacks another +2 if Stacking is ON!)."
                        )
                        RuleCardItem(
                            face = CardFace(CardColor.WILD, CardValue.WILD_DRAW_FOUR),
                            side = CardSide.LIGHT,
                            title = "Wild & Wild +4",
                            desc = "Pick any color you want! Wild +4 also makes the next player draw 4."
                        )
                    } else {
                        RuleCardItem(
                            face = CardFace(CardColor.YELLOW, CardValue.FLIP),
                            side = CardSide.LIGHT,
                            title = "FLIP Card!",
                            desc = "Flips EVERY card in every hand and the whole table between the sunny Light Side and the neon Dark Side!"
                        )
                        RuleCardItem(
                            face = CardFace(CardColor.RED, CardValue.DRAW_ONE),
                            side = CardSide.LIGHT,
                            title = "Light Side: Draw One (+1)",
                            desc = "Next player draws 1 card (or stacks another +1)."
                        )
                        RuleCardItem(
                            face = CardFace(CardColor.PINK, CardValue.DRAW_FIVE),
                            side = CardSide.DARK,
                            title = "Dark Side: Draw Five (+5)",
                            desc = "Whoa! Next player must draw 5 cards (or stack another +5!)."
                        )
                        RuleCardItem(
                            face = CardFace(CardColor.TEAL, CardValue.SKIP_EVERYONE),
                            side = CardSide.DARK,
                            title = "Dark Side: Skip Everyone",
                            desc = "Skips ALL other players—you immediately take another turn!"
                        )
                        RuleCardItem(
                            face = CardFace(CardColor.WILD, CardValue.WILD_DRAW_COLOR),
                            side = CardSide.DARK,
                            title = "Dark Side: Wild Draw Color",
                            desc = "Pick a Dark color—the next player draws cards until they find that color!"
                        )
                    }
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("rules_got_it_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Got It!", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun RuleCardItem(
    face: CardFace,
    side: CardSide,
    title: String,
    desc: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UnoCardFaceView(face = face, side = side, width = 52.dp)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
