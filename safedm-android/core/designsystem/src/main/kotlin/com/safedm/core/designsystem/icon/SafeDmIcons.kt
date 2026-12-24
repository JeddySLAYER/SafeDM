package com.safedm.core.designsystem.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Icônes SafeDM : trait de 2 dp sur une grille 24, bouts arrondis (identiques au canevas V2).
 * Teintées par `Icon(tint = …)` : la couleur de tracé ci-dessous est remplacée.
 * Généré depuis les maquettes ; pour ajouter une icône, ajouter une entrée avec ses tracés SVG.
 */
object SafeDmIcons {
    val ArrowBack: ImageVector by lazy {
        strokeIcon(
            "ArrowBack",
        "M19 12H5M11 6l-6 6 6 6",
        )
    }

    val Battery: ImageVector by lazy {
        strokeIcon(
            "Battery",
        "M5,7h12a2,2 0 0 1 2,2v6a2,2 0 0 1 -2,2h-12a2,2 0 0 1 -2,-2v-6a2,2 0 0 1 2,-2z",
        "M21 11v2M6 10v4M9 10v4",
        )
    }

    val Bell: ImageVector by lazy {
        strokeIcon(
            "Bell",
        "M6 16v-5a6 6 0 0112 0v5l2 2H4z",
        "M10 21a2 2 0 004 0",
        )
    }

    val Book: ImageVector by lazy {
        strokeIcon(
            "Book",
        "M4 5a2 2 0 012-2h13v16H6a2 2 0 00-2 2z",
        "M4 19V5",
        )
    }

    val Check: ImageVector by lazy {
        strokeIcon(
            "Check",
        "M5 12l5 5 9-10",
        )
    }

    val ChevronRight: ImageVector by lazy {
        strokeIcon(
            "ChevronRight",
        "M9 6l6 6-6 6",
        )
    }

    val Clock: ImageVector by lazy {
        strokeIcon(
            "Clock",
        "M3,12a9,9 0 1,0 18,0a9,9 0 1,0 -18,0",
        "M12 7v5l3 2",
        )
    }

    val Close: ImageVector by lazy {
        strokeIcon(
            "Close",
        "M6 6l12 12M18 6L6 18",
        )
    }

    val Cloud: ImageVector by lazy {
        strokeIcon(
            "Cloud",
        "M7 18a4 4 0 01-.5-8 6 6 0 0111.5 1.5A3.5 3.5 0 0117.5 18z",
        )
    }

    val Copy: ImageVector by lazy {
        strokeIcon(
            "Copy",
        "M10,8h8a2,2 0 0 1 2,2v8a2,2 0 0 1 -2,2h-8a2,2 0 0 1 -2,-2v-8a2,2 0 0 1 2,-2z",
        "M16 8V5a1 1 0 00-1-1H5a1 1 0 00-1 1v10a1 1 0 001 1h3",
        )
    }

    val Eye: ImageVector by lazy {
        strokeIcon(
            "Eye",
        "M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12z",
        "M9,12a3,3 0 1,0 6,0a3,3 0 1,0 -6,0",
        )
    }

    val File: ImageVector by lazy {
        strokeIcon(
            "File",
        "M7 3h7l5 5v13H7z",
        "M14 3v5h5",
        )
    }

    val Flag: ImageVector by lazy {
        strokeIcon(
            "Flag",
        "M5 21V4h11l-2 4 2 4H5",
        )
    }

    val Settings: ImageVector by lazy {
        strokeIcon(
            "Settings",
        "M9,12a3,3 0 1,0 6,0a3,3 0 1,0 -6,0",
        "M12 2.5v3M12 18.5v3M2.5 12h3M18.5 12h3M5.3 5.3l2.1 2.1M16.6 16.6l2.1 2.1M5.3 18.7l2.1-2.1M16.6 7.4l2.1-2.1",
        )
    }

    val Help: ImageVector by lazy {
        strokeIcon(
            "Help",
        "M3,12a9,9 0 1,0 18,0a9,9 0 1,0 -18,0",
        "M9.5 9.5a2.5 2.5 0 114 2c-.9.6-1.5 1.1-1.5 2.5M12 17h.01",
        )
    }

    val Home: ImageVector by lazy {
        strokeIcon(
            "Home",
        "M4 10.5L12 4l8 6.5V20h-5v-6H9v6H4z",
        )
    }

    val Info: ImageVector by lazy {
        strokeIcon(
            "Info",
        "M3,12a9,9 0 1,0 18,0a9,9 0 1,0 -18,0",
        "M12 11v5M12 8h.01",
        )
    }

    val Link: ImageVector by lazy {
        strokeIcon(
            "Link",
        "M10 14a4 4 0 005.7 0l3-3a4 4 0 00-5.7-5.7l-1 1",
        "M14 10a4 4 0 00-5.7 0l-3 3a4 4 0 005.7 5.7l1-1",
        )
    }

    val List: ImageVector by lazy {
        strokeIcon(
            "List",
        "M8 6h12M8 12h12M8 18h12M4 6h.01M4 12h.01M4 18h.01",
        )
    }

    val Lock: ImageVector by lazy {
        strokeIcon(
            "Lock",
        "M7,11h10a2,2 0 0 1 2,2v6a2,2 0 0 1 -2,2h-10a2,2 0 0 1 -2,-2v-6a2,2 0 0 1 2,-2z",
        "M8 11V7a4 4 0 018 0v4",
        )
    }

    val Money: ImageVector by lazy {
        strokeIcon(
            "Money",
        "M4.5,6h15a2,2 0 0 1 2,2v8a2,2 0 0 1 -2,2h-15a2,2 0 0 1 -2,-2v-8a2,2 0 0 1 2,-2z",
        "M9.5,12a2.5,2.5 0 1,0 5,0a2.5,2.5 0 1,0 -5,0",
        "M6 9v.01M18 15v.01",
        )
    }

    val Paste: ImageVector by lazy {
        strokeIcon(
            "Paste",
        "M8,4h8a1,1 0 0 1 1,1v2a1,1 0 0 1 -1,1h-8a1,1 0 0 1 -1,-1v-2a1,1 0 0 1 1,-1z",
        "M7 6H5v15h14V6h-2",
        )
    }

    val Phone: ImageVector by lazy {
        strokeIcon(
            "Phone",
        "M9,2.5h6a2,2 0 0 1 2,2v15a2,2 0 0 1 -2,2h-6a2,2 0 0 1 -2,-2v-15a2,2 0 0 1 2,-2z",
        "M11 18h2",
        )
    }

    val Play: ImageVector by lazy {
        strokeIcon(
            "Play",
        "M8 5l11 7-11 7z",
        )
    }

    val Activity: ImageVector by lazy {
        strokeIcon(
            "Activity",
        "M3 12h4l3-7 4 14 3-7h4",
        )
    }

    val QrCode: ImageVector by lazy {
        strokeIcon(
            "QrCode",
        "M5,4h4a1,1 0 0 1 1,1v4a1,1 0 0 1 -1,1h-4a1,1 0 0 1 -1,-1v-4a1,1 0 0 1 1,-1z",
        "M15,4h4a1,1 0 0 1 1,1v4a1,1 0 0 1 -1,1h-4a1,1 0 0 1 -1,-1v-4a1,1 0 0 1 1,-1z",
        "M5,14h4a1,1 0 0 1 1,1v4a1,1 0 0 1 -1,1h-4a1,1 0 0 1 -1,-1v-4a1,1 0 0 1 1,-1z",
        "M14 14h2v2h-2zM18 18h2v2h-2zM14 18h2M18 14h2",
        )
    }

    val Redirect: ImageVector by lazy {
        strokeIcon(
            "Redirect",
        "M5 12h14M13 6l6 6-6 6",
        )
    }

    val Refresh: ImageVector by lazy {
        strokeIcon(
            "Refresh",
        "M20 11a8 8 0 10-2.3 6.3",
        "M20 4v7h-7",
        )
    }

    val Search: ImageVector by lazy {
        strokeIcon(
            "Search",
        "M4.5,11a6.5,6.5 0 1,0 13,0a6.5,6.5 0 1,0 -13,0",
        "M20 20l-4.2-4.2",
        )
    }

    val Share: ImageVector by lazy {
        strokeIcon(
            "Share",
        "M3.5,12a2.5,2.5 0 1,0 5,0a2.5,2.5 0 1,0 -5,0",
        "M15.5,6a2.5,2.5 0 1,0 5,0a2.5,2.5 0 1,0 -5,0",
        "M15.5,18a2.5,2.5 0 1,0 5,0a2.5,2.5 0 1,0 -5,0",
        "M8.2 10.8l7.6-3.6M8.2 13.2l7.6 3.6",
        )
    }

    val ShieldCheck: ImageVector by lazy {
        strokeIcon(
            "ShieldCheck",
        "M12 3l7 3v6c0 4.5-3 7.8-7 9-4-1.2-7-4.5-7-9V6z",
        "M9 12l2 2 4-4",
        )
    }

    val ShieldAlert: ImageVector by lazy {
        strokeIcon(
            "ShieldAlert",
        "M12 3l7 3v6c0 4.5-3 7.8-7 9-4-1.2-7-4.5-7-9V6z",
        "M12 8v5M12 16h.01",
        )
    }

    val Sparkle: ImageVector by lazy {
        strokeIcon(
            "Sparkle",
        "M12 3v4M12 17v4M3 12h4M17 12h4M6 6l2.5 2.5M15.5 15.5L18 18M6 18l2.5-2.5M15.5 8.5L18 6",
        )
    }

    val Target: ImageVector by lazy {
        strokeIcon(
            "Target",
        "M4,12a8,8 0 1,0 16,0a8,8 0 1,0 -16,0",
        "M8,12a4,4 0 1,0 8,0a4,4 0 1,0 -8,0",
        "M11.5,12a0.5,0.5 0 1,0 1,0a0.5,0.5 0 1,0 -1,0",
        )
    }

    val Trash: ImageVector by lazy {
        strokeIcon(
            "Trash",
        "M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3",
        )
    }

    val User: ImageVector by lazy {
        strokeIcon(
            "User",
        "M8,8a4,4 0 1,0 8,0a4,4 0 1,0 -8,0",
        "M4 21c1.5-4 4.5-6 8-6s6.5 2 8 6",
        )
    }

    val Community: ImageVector by lazy {
        strokeIcon(
            "Community",
        "M5.5,8a3.5,3.5 0 1,0 7,0a3.5,3.5 0 1,0 -7,0",
        "M2.5 20c1-3.5 3.5-5 6.5-5s5.5 1.5 6.5 5",
        "M16 4.6a3.5 3.5 0 010 6.8M18 15c2 .6 3 2.2 3.5 5",
        )
    }

    val Warning: ImageVector by lazy {
        strokeIcon(
            "Warning",
        "M12 9v4M12 17h.01",
        "M10.3 3.9L2.4 18a2 2 0 001.7 3h15.8a2 2 0 001.7-3L13.7 3.9a2 2 0 00-3.4 0z",
        )
    }

    val Wifi: ImageVector by lazy {
        strokeIcon(
            "Wifi",
        "M2 8.5a15 15 0 0120 0M5 12a10 10 0 0114 0M8.5 15.5a5 5 0 017 0",
        "M12 19h.01",
        )
    }
    val Trend: ImageVector by lazy {
        strokeIcon(
            "Trend",
            "M3 17l6-6 4 4 8-8",
            "M14 7h7v7",
        )
    }

    val Flash: ImageVector by lazy {
        strokeIcon(
            "Flash",
            "M8 2h8v5l-2 3v11h-4V10L8 7z",
            "M12 13v2",
        )
    }

    val Mail: ImageVector by lazy {
        strokeIcon(
            "Mail",
            "M5,5h14a2,2 0 0 1 2,2v10a2,2 0 0 1 -2,2h-14a2,2 0 0 1 -2,-2v-10a2,2 0 0 1 2,-2z",
            "M3 7l9 6 9-6",
        )
    }
}

private fun strokeIcon(name: String, vararg paths: String): ImageVector =
    ImageVector.Builder(
        name = "SafeDm.$name",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        paths.forEach { d ->
            addPath(
                pathData = addPathNodes(d),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()
