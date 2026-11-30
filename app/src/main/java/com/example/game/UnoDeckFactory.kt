package com.example.game

import kotlin.random.Random

object UnoDeckFactory {

    /**
     * Builds an official 108-card Classic UNO deck.
     */
    fun createClassicDeck(random: Random = Random.Default): List<UnoCard> {
        val faces = mutableListOf<CardFace>()
        val numbersOneToNine = listOf(
            CardValue.ONE, CardValue.TWO, CardValue.THREE, CardValue.FOUR,
            CardValue.FIVE, CardValue.SIX, CardValue.SEVEN, CardValue.EIGHT, CardValue.NINE
        )

        for (color in CardColor.LIGHT_COLORS) {
            faces += CardFace(color, CardValue.ZERO)
            for (num in numbersOneToNine) {
                faces += CardFace(color, num)
                faces += CardFace(color, num)
            }
            repeat(2) {
                faces += CardFace(color, CardValue.SKIP)
                faces += CardFace(color, CardValue.REVERSE)
                faces += CardFace(color, CardValue.DRAW_TWO)
            }
        }
        repeat(4) {
            faces += CardFace(CardColor.WILD, CardValue.WILD)
            faces += CardFace(CardColor.WILD, CardValue.WILD_DRAW_FOUR)
        }

        return faces
            .mapIndexed { idx, face -> UnoCard(id = "c_$idx", lightFace = face, darkFace = null) }
            .shuffled(random)
    }

    /**
     * Builds an official 112-card double-sided UNO Flip! deck.
     * Every card has both a Light face and a Dark face paired randomly.
     */
    fun createFlipDeck(random: Random = Random.Default): List<UnoCard> {
        val numbersOneToNine = listOf(
            CardValue.ONE, CardValue.TWO, CardValue.THREE, CardValue.FOUR,
            CardValue.FIVE, CardValue.SIX, CardValue.SEVEN, CardValue.EIGHT, CardValue.NINE
        )

        val lightFaces = mutableListOf<CardFace>()
        for (color in CardColor.LIGHT_COLORS) {
            for (num in numbersOneToNine) {
                lightFaces += CardFace(color, num)
                lightFaces += CardFace(color, num)
            }
            repeat(2) {
                lightFaces += CardFace(color, CardValue.DRAW_ONE)
                lightFaces += CardFace(color, CardValue.SKIP)
                lightFaces += CardFace(color, CardValue.REVERSE)
                lightFaces += CardFace(color, CardValue.FLIP)
            }
        }
        repeat(4) {
            lightFaces += CardFace(CardColor.WILD, CardValue.WILD)
            lightFaces += CardFace(CardColor.WILD, CardValue.WILD_DRAW_TWO)
        }

        val darkFaces = mutableListOf<CardFace>()
        for (color in CardColor.DARK_COLORS) {
            for (num in numbersOneToNine) {
                darkFaces += CardFace(color, num)
                darkFaces += CardFace(color, num)
            }
            repeat(2) {
                darkFaces += CardFace(color, CardValue.DRAW_FIVE)
                darkFaces += CardFace(color, CardValue.SKIP_EVERYONE)
                darkFaces += CardFace(color, CardValue.REVERSE)
                darkFaces += CardFace(color, CardValue.FLIP)
            }
        }
        repeat(4) {
            darkFaces += CardFace(CardColor.WILD, CardValue.WILD)
            darkFaces += CardFace(CardColor.WILD, CardValue.WILD_DRAW_COLOR)
        }

        val shuffledDark = darkFaces.shuffled(random)
        return lightFaces.indices
            .map { idx ->
                UnoCard(
                    id = "f_$idx",
                    lightFace = lightFaces[idx],
                    darkFace = shuffledDark[idx]
                )
            }
            .shuffled(random)
    }
}
