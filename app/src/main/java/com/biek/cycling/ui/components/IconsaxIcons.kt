package com.biek.cycling.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Custom Iconsax-style Linear icons (1.65dp stroke, rounded caps & joins, organic squircle curves)
 * matching the Revo Wheel reference design.
 */
object IconsaxIcons {

    // 1. Rounded Home with centered door arch (exact Iconsax Home-2)
    val Home: ImageVector by lazy {
        ImageVector.Builder(
            name = "IconsaxHome",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.02f, 2.84f)
                lineTo(3.63f, 7.04f)
                curveTo(2.73f, 7.74f, 2.0f, 9.23f, 2.0f, 10.36f)
                verticalLineTo(17.77f)
                curveTo(2.0f, 20.09f, 3.89f, 21.99f, 6.21f, 21.99f)
                horizontalLineTo(17.79f)
                curveTo(20.11f, 21.99f, 22.0f, 20.09f, 22.0f, 17.78f)
                verticalLineTo(10.5f)
                curveTo(22.0f, 9.29f, 21.19f, 7.74f, 20.2f, 7.05f)
                lineTo(14.02f, 2.72f)
                curveTo(12.62f, 1.74f, 10.37f, 1.79f, 9.02f, 2.84f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12.0f, 17.99f)
                verticalLineTo(14.99f)
            }
        }.build()
    }

    // 2. S-curve Route with start/end pins (exact Revo Wheel 2nd navbar icon!)
    val Route: ImageVector by lazy {
        ImageVector.Builder(
            name = "IconsaxRoute",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Start circle (bottom-left)
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.0f, 19.0f)
                moveToRelative(-2.5f, 0f)
                arcToRelative(2.5f, 2.5f, 0f, true, true, 5.0f, 0f)
                arcToRelative(2.5f, 2.5f, 0f, true, true, -5.0f, 0f)
            }
            // End circle (top-right)
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18.0f, 5.0f)
                moveToRelative(-2.5f, 0f)
                arcToRelative(2.5f, 2.5f, 0f, true, true, 5.0f, 0f)
                arcToRelative(2.5f, 2.5f, 0f, true, true, -5.0f, 0f)
            }
            // Smooth S-curve path connecting them
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.5f, 19.0f)
                horizontalLineTo(14.0f)
                curveTo(16.21f, 19.0f, 18.0f, 17.21f, 18.0f, 15.0f)
                curveTo(18.0f, 12.79f, 16.21f, 11.0f, 14.0f, 11.0f)
                horizontalLineTo(10.0f)
                curveTo(7.79f, 11.0f, 6.0f, 9.21f, 6.0f, 7.0f)
                curveTo(6.0f, 5.9f, 6.9f, 5.0f, 8.0f, 5.0f)
                horizontalLineTo(15.5f)
            }
        }.build()
    }

    // 3. Modern 4-element Stats / Activity Grid (echoing Revo Wheel 4th navbar icon!)
    val ActivityGrid: ImageVector by lazy {
        ImageVector.Builder(
            name = "IconsaxActivityGrid",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Top-left rounded square
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.0f, 3.0f)
                horizontalLineTo(8.5f)
                curveTo(9.88f, 3.0f, 10.5f, 3.62f, 10.5f, 5.0f)
                verticalLineTo(8.5f)
                curveTo(10.5f, 9.88f, 9.88f, 10.5f, 8.5f, 10.5f)
                horizontalLineTo(5.0f)
                curveTo(3.62f, 10.5f, 3.0f, 9.88f, 3.0f, 8.5f)
                verticalLineTo(5.0f)
                curveTo(3.0f, 3.62f, 3.62f, 3.0f, 5.0f, 3.0f)
                close()
            }
            // Top-right circle
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17.25f, 6.75f)
                moveToRelative(-3.75f, 0f)
                arcToRelative(3.75f, 3.75f, 0f, true, true, 7.5f, 0f)
                arcToRelative(3.75f, 3.75f, 0f, true, true, -7.5f, 0f)
            }
            // Bottom-left rounded square
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.0f, 13.5f)
                horizontalLineTo(8.5f)
                curveTo(9.88f, 13.5f, 10.5f, 14.12f, 10.5f, 15.5f)
                verticalLineTo(19.0f)
                curveTo(10.5f, 20.38f, 9.88f, 21.0f, 8.5f, 21.0f)
                horizontalLineTo(5.0f)
                curveTo(3.62f, 21.0f, 3.0f, 20.38f, 3.0f, 19.0f)
                verticalLineTo(15.5f)
                curveTo(3.0f, 14.12f, 3.62f, 13.5f, 5.0f, 13.5f)
                close()
            }
            // Bottom-right rounded square
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15.5f, 13.5f)
                horizontalLineTo(19.0f)
                curveTo(20.38f, 13.5f, 21.0f, 14.12f, 21.0f, 15.5f)
                verticalLineTo(19.0f)
                curveTo(21.0f, 20.38f, 20.38f, 21.0f, 19.0f, 21.0f)
                horizontalLineTo(15.5f)
                curveTo(14.12f, 21.0f, 13.5f, 20.38f, 13.5f, 19.0f)
                verticalLineTo(15.5f)
                curveTo(13.5f, 14.12f, 14.12f, 13.5f, 15.5f, 13.5f)
                close()
            }
        }.build()
    }

    // 4. Soft Rounded Profile / Safety User (exact Iconsax User linear)
    val Profile: ImageVector by lazy {
        ImageVector.Builder(
            name = "IconsaxProfile",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12.0f, 7.0f)
                moveToRelative(-4.2f, 0f)
                arcToRelative(4.2f, 4.2f, 0f, true, true, 8.4f, 0f)
                arcToRelative(4.2f, 4.2f, 0f, true, true, -8.4f, 0f)
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.0f, 20.5f)
                curveTo(4.0f, 16.9f, 7.58f, 14.5f, 12.0f, 14.5f)
                curveTo(16.42f, 14.5f, 20.0f, 16.9f, 20.0f, 20.5f)
            }
        }.build()
    }

    // 5. Staggered 3-line Menu (exact top-left icon in Revo Wheel!)
    val MenuStaggered: ImageVector by lazy {
        ImageVector.Builder(
            name = "IconsaxMenuStaggered",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(4.5f, 7.0f)
                horizontalLineTo(19.5f)
                moveTo(4.5f, 12.0f)
                horizontalLineTo(15.0f)
                moveTo(4.5f, 17.0f)
                horizontalLineTo(11.0f)
            }
        }.build()
    }

    // 6. Soft Rounded Notification Bell (exact Iconsax Notification linear)
    val Bell: ImageVector by lazy {
        ImageVector.Builder(
            name = "IconsaxBell",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12.0f, 3.0f)
                curveTo(8.69f, 3.0f, 6.0f, 5.69f, 6.0f, 9.0f)
                verticalLineTo(11.89f)
                curveTo(6.0f, 12.5f, 5.74f, 13.43f, 5.43f, 13.95f)
                lineTo(4.28f, 15.86f)
                curveTo(3.57f, 17.04f, 4.06f, 18.36f, 5.36f, 18.8f)
                curveTo(9.69f, 20.24f, 14.31f, 20.24f, 18.64f, 18.8f)
                curveTo(19.85f, 18.4f, 20.38f, 16.96f, 19.72f, 15.86f)
                lineTo(18.57f, 13.95f)
                curveTo(18.26f, 13.43f, 18.0f, 12.5f, 18.0f, 11.89f)
                verticalLineTo(9.0f)
                curveTo(18.0f, 5.69f, 15.31f, 3.0f, 12.0f, 3.0f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(14.5f, 20.0f)
                curveTo(14.5f, 21.38f, 13.38f, 22.5f, 12.0f, 22.5f)
                curveTo(10.62f, 22.5f, 9.5f, 21.38f, 9.5f, 20.0f)
            }
        }.build()
    }
}
