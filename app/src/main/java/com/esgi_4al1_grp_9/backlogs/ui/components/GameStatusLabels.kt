package com.esgi_4al1_grp_9.backlogs.ui.components

import com.esgi_4al1_grp_9.backlogs.domain.model.GameStatus

/** French label shown in the UI. */
val GameStatus.label: String
    get() = when (this) {
        GameStatus.TODO -> "À faire"
        GameStatus.IN_PROGRESS -> "En cours"
        GameStatus.DONE -> "Terminé"
        GameStatus.DROPPED -> "Abandonné"
    }

/** Display order from the mockups (differs from the enum's declaration order). */
val GameStatusDisplayOrder = listOf(
    GameStatus.TODO,
    GameStatus.IN_PROGRESS,
    GameStatus.DONE,
    GameStatus.DROPPED,
)
