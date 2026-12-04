package com.efenlbnt.fitnesslog.ui.routines

import androidx.compose.material.icons.materialIcon
import androidx.compose.material.icons.materialPath
import androidx.compose.ui.graphics.vector.ImageVector

// Material "DragHandle" and "Remove" icons, which are not part of material-icons-core.

internal val DragHandleIcon: ImageVector by lazy {
    materialIcon(name = "Filled.DragHandle") {
        materialPath {
            moveTo(20f, 9f)
            horizontalLineTo(4f)
            verticalLineToRelative(2f)
            horizontalLineToRelative(16f)
            verticalLineTo(9f)
            close()
            moveTo(4f, 15f)
            horizontalLineToRelative(16f)
            verticalLineToRelative(-2f)
            horizontalLineTo(4f)
            verticalLineToRelative(2f)
            close()
        }
    }
}

internal val RemoveIcon: ImageVector by lazy {
    materialIcon(name = "Filled.Remove") {
        materialPath {
            moveTo(19f, 13f)
            horizontalLineTo(5f)
            verticalLineToRelative(-2f)
            horizontalLineToRelative(14f)
            verticalLineToRelative(2f)
            close()
        }
    }
}
