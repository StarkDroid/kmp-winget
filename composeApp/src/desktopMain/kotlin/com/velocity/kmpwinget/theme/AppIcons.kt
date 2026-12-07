package com.velocity.kmpwinget.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * The subset of Material icons this app actually uses.
 *
 * Path data was extracted from the Material icons shipped by
 * `material-icons-extended`. Vendoring the used set avoids shipping the
 * full ~36 MB icons library in the distribution. Two-tone variants are
 * rendered as solid filled paths.
 */
object AppIcons {
    val Apps: ImageVector by lazy {
        ImageVector.Builder(
            name = "Apps",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(4.0f, 8.0f)
            horizontalLineToRelative(4.0f)
            lineTo(8.0f, 4.0f)
            lineTo(4.0f, 4.0f)
            verticalLineToRelative(4.0f)
            close()
            moveTo(10.0f, 20.0f)
            horizontalLineToRelative(4.0f)
            verticalLineToRelative(-4.0f)
            horizontalLineToRelative(-4.0f)
            verticalLineToRelative(4.0f)
            close()
            moveTo(4.0f, 20.0f)
            horizontalLineToRelative(4.0f)
            verticalLineToRelative(-4.0f)
            lineTo(4.0f, 16.0f)
            verticalLineToRelative(4.0f)
            close()
            moveTo(4.0f, 14.0f)
            horizontalLineToRelative(4.0f)
            verticalLineToRelative(-4.0f)
            lineTo(4.0f, 10.0f)
            verticalLineToRelative(4.0f)
            close()
            moveTo(10.0f, 14.0f)
            horizontalLineToRelative(4.0f)
            verticalLineToRelative(-4.0f)
            horizontalLineToRelative(-4.0f)
            verticalLineToRelative(4.0f)
            close()
            moveTo(16.0f, 4.0f)
            verticalLineToRelative(4.0f)
            horizontalLineToRelative(4.0f)
            lineTo(20.0f, 4.0f)
            horizontalLineToRelative(-4.0f)
            close()
            moveTo(10.0f, 8.0f)
            horizontalLineToRelative(4.0f)
            lineTo(14.0f, 4.0f)
            horizontalLineToRelative(-4.0f)
            verticalLineToRelative(4.0f)
            close()
            moveTo(16.0f, 14.0f)
            horizontalLineToRelative(4.0f)
            verticalLineToRelative(-4.0f)
            horizontalLineToRelative(-4.0f)
            verticalLineToRelative(4.0f)
            close()
            moveTo(16.0f, 20.0f)
            horizontalLineToRelative(4.0f)
            verticalLineToRelative(-4.0f)
            horizontalLineToRelative(-4.0f)
            verticalLineToRelative(4.0f)
            close()
        }.build()
    }

    val ArrowDownward: ImageVector by lazy {
        ImageVector.Builder(
            name = "ArrowDownward",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(20.0f, 12.0f)
            lineToRelative(-1.41f, -1.41f)
            lineTo(13.0f, 16.17f)
            verticalLineTo(4.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(12.17f)
            lineToRelative(-5.58f, -5.59f)
            lineTo(4.0f, 12.0f)
            lineToRelative(8.0f, 8.0f)
            lineToRelative(8.0f, -8.0f)
            close()
        }.build()
    }

    val ArrowDropDown: ImageVector by lazy {
        ImageVector.Builder(
            name = "ArrowDropDown",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(7.0f, 10.0f)
            lineToRelative(5.0f, 5.0f)
            lineToRelative(5.0f, -5.0f)
            horizontalLineTo(7.0f)
            close()
        }.build()
    }

    val ArrowForward: ImageVector by lazy {
        ImageVector.Builder(
            name = "ArrowForward",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(12.0f, 4.0f)
            lineToRelative(-1.41f, 1.41f)
            lineTo(16.17f, 11.0f)
            horizontalLineTo(4.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(12.17f)
            lineToRelative(-5.58f, 5.59f)
            lineTo(12.0f, 20.0f)
            lineToRelative(8.0f, -8.0f)
            lineToRelative(-8.0f, -8.0f)
            close()
        }.build()
    }

    val ArrowUpward: ImageVector by lazy {
        ImageVector.Builder(
            name = "ArrowUpward",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(4.0f, 12.0f)
            lineToRelative(1.41f, 1.41f)
            lineTo(11.0f, 7.83f)
            verticalLineTo(20.0f)
            horizontalLineToRelative(2.0f)
            verticalLineTo(7.83f)
            lineToRelative(5.58f, 5.59f)
            lineTo(20.0f, 12.0f)
            lineToRelative(-8.0f, -8.0f)
            lineToRelative(-8.0f, 8.0f)
            close()
        }.build()
    }

    val Bluetooth: ImageVector by lazy {
        ImageVector.Builder(
            name = "Bluetooth",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(17.71f, 7.71f)
            lineTo(12.0f, 2.0f)
            horizontalLineToRelative(-1.0f)
            verticalLineToRelative(7.59f)
            lineTo(6.41f, 5.0f)
            lineTo(5.0f, 6.41f)
            lineTo(10.59f, 12.0f)
            lineTo(5.0f, 17.59f)
            lineTo(6.41f, 19.0f)
            lineTo(11.0f, 14.41f)
            lineTo(11.0f, 22.0f)
            horizontalLineToRelative(1.0f)
            lineToRelative(5.71f, -5.71f)
            lineToRelative(-4.3f, -4.29f)
            lineToRelative(4.3f, -4.29f)
            close()
            moveTo(13.0f, 5.83f)
            lineToRelative(1.88f, 1.88f)
            lineTo(13.0f, 9.59f)
            lineTo(13.0f, 5.83f)
            close()
            moveTo(14.88f, 16.29f)
            lineTo(13.0f, 18.17f)
            verticalLineToRelative(-3.76f)
            lineToRelative(1.88f, 1.88f)
            close()
        }.build()
    }

    val Build: ImageVector by lazy {
        ImageVector.Builder(
            name = "Build",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(11.92f, 8.28f)
            curveToRelative(0.24f, -1.4f, -0.16f, -2.89f, -1.24f, -3.96f)
            curveToRelative(-0.94f, -0.95f, -2.2f, -1.39f, -3.44f, -1.32f)
            lineToRelative(3.09f, 3.09f)
            lineToRelative(-4.24f, 4.24f)
            lineTo(3.0f, 7.24f)
            curveToRelative(-0.07f, 1.24f, 0.37f, 2.49f, 1.31f, 3.44f)
            curveToRelative(1.04f, 1.04f, 2.47f, 1.45f, 3.83f, 1.25f)
            curveToRelative(0.71f, -0.1f, 1.4f, -0.38f, 2.0f, -0.82f)
            lineToRelative(9.46f, 9.46f)
            lineToRelative(0.88f, -0.88f)
            lineToRelative(-9.45f, -9.45f)
            curveToRelative(0.47f, -0.6f, 0.77f, -1.26f, 0.89f, -1.96f)
            close()
            moveTo(22.61f, 18.97f)
            lineTo(13.54f, 9.9f)
            curveToRelative(0.93f, -2.34f, 0.45f, -5.1f, -1.44f, -7.0f)
            curveTo(9.8f, 0.6f, 6.22f, 0.39f, 3.67f, 2.25f)
            lineTo(7.5f, 6.08f)
            lineTo(6.08f, 7.5f)
            lineTo(2.25f, 3.67f)
            curveTo(0.39f, 6.21f, 0.6f, 9.79f, 2.9f, 12.09f)
            curveToRelative(1.86f, 1.86f, 4.57f, 2.35f, 6.89f, 1.48f)
            lineToRelative(9.11f, 9.11f)
            curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0.0f)
            lineToRelative(2.3f, -2.3f)
            curveToRelative(0.4f, -0.38f, 0.4f, -1.02f, 0.0f, -1.41f)
            close()
            moveTo(19.61f, 20.57f)
            lineToRelative(-9.46f, -9.46f)
            curveToRelative(-0.61f, 0.45f, -1.29f, 0.72f, -2.0f, 0.82f)
            curveToRelative(-1.36f, 0.2f, -2.79f, -0.21f, -3.83f, -1.25f)
            curveToRelative(-0.95f, -0.94f, -1.39f, -2.2f, -1.32f, -3.44f)
            lineToRelative(3.09f, 3.09f)
            lineToRelative(4.24f, -4.24f)
            lineTo(7.24f, 3.0f)
            curveToRelative(1.24f, -0.07f, 2.49f, 0.37f, 3.44f, 1.31f)
            curveToRelative(1.08f, 1.08f, 1.49f, 2.57f, 1.24f, 3.96f)
            curveToRelative(-0.12f, 0.7f, -0.42f, 1.36f, -0.88f, 1.95f)
            lineToRelative(9.45f, 9.45f)
            lineToRelative(-0.88f, 0.9f)
            close()
        }.build()
    }

    val Business: ImageVector by lazy {
        ImageVector.Builder(
            name = "Business",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(12.0f, 11.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(8.0f)
            lineTo(20.0f, 9.0f)
            horizontalLineToRelative(-8.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(16.0f, 11.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(-2.0f)
            close()
            moveTo(16.0f, 15.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(-2.0f)
            close()
            moveTo(16.0f, 15.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(-2.0f)
            close()
            moveTo(16.0f, 11.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(-2.0f)
            close()
            moveTo(22.0f, 7.0f)
            lineTo(12.0f, 7.0f)
            lineTo(12.0f, 3.0f)
            lineTo(2.0f, 3.0f)
            verticalLineToRelative(18.0f)
            horizontalLineToRelative(20.0f)
            lineTo(22.0f, 7.0f)
            close()
            moveTo(6.0f, 19.0f)
            lineTo(4.0f, 19.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(6.0f, 15.0f)
            lineTo(4.0f, 15.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(6.0f, 11.0f)
            lineTo(4.0f, 11.0f)
            lineTo(4.0f, 9.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(6.0f, 7.0f)
            lineTo(4.0f, 7.0f)
            lineTo(4.0f, 5.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(10.0f, 19.0f)
            lineTo(8.0f, 19.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(10.0f, 15.0f)
            lineTo(8.0f, 15.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(10.0f, 11.0f)
            lineTo(8.0f, 11.0f)
            lineTo(8.0f, 9.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(10.0f, 7.0f)
            lineTo(8.0f, 7.0f)
            lineTo(8.0f, 5.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(20.0f, 19.0f)
            horizontalLineToRelative(-8.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(-2.0f)
            lineTo(12.0f, 9.0f)
            horizontalLineToRelative(8.0f)
            verticalLineToRelative(10.0f)
            close()
        }.build()
    }

    val Cached: ImageVector by lazy {
        ImageVector.Builder(
            name = "Cached",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(19.0f, 8.0f)
            lineToRelative(-4.0f, 4.0f)
            horizontalLineToRelative(3.0f)
            curveToRelative(0.0f, 3.31f, -2.69f, 6.0f, -6.0f, 6.0f)
            curveToRelative(-1.01f, 0.0f, -1.97f, -0.25f, -2.8f, -0.7f)
            lineToRelative(-1.46f, 1.46f)
            curveTo(8.97f, 19.54f, 10.43f, 20.0f, 12.0f, 20.0f)
            curveToRelative(4.42f, 0.0f, 8.0f, -3.58f, 8.0f, -8.0f)
            horizontalLineToRelative(3.0f)
            lineToRelative(-4.0f, -4.0f)
            close()
            moveTo(6.0f, 12.0f)
            curveToRelative(0.0f, -3.31f, 2.69f, -6.0f, 6.0f, -6.0f)
            curveToRelative(1.01f, 0.0f, 1.97f, 0.25f, 2.8f, 0.7f)
            lineToRelative(1.46f, -1.46f)
            curveTo(15.03f, 4.46f, 13.57f, 4.0f, 12.0f, 4.0f)
            curveToRelative(-4.42f, 0.0f, -8.0f, 3.58f, -8.0f, 8.0f)
            horizontalLineTo(1.0f)
            lineToRelative(4.0f, 4.0f)
            lineToRelative(4.0f, -4.0f)
            horizontalLineTo(6.0f)
            close()
        }.build()
    }

    val Check: ImageVector by lazy {
        ImageVector.Builder(
            name = "Check",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(9.0f, 16.17f)
            lineTo(4.83f, 12.0f)
            lineToRelative(-1.42f, 1.41f)
            lineTo(9.0f, 19.0f)
            lineTo(21.0f, 7.0f)
            lineToRelative(-1.41f, -1.41f)
            lineTo(9.0f, 16.17f)
            close()
        }.build()
    }

    val CheckCircle: ImageVector by lazy {
        ImageVector.Builder(
            name = "CheckCircle",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(12.0f, 4.0f)
            curveToRelative(-4.41f, 0.0f, -8.0f, 3.59f, -8.0f, 8.0f)
            reflectiveCurveToRelative(3.59f, 8.0f, 8.0f, 8.0f)
            reflectiveCurveToRelative(8.0f, -3.59f, 8.0f, -8.0f)
            reflectiveCurveToRelative(-3.59f, -8.0f, -8.0f, -8.0f)
            close()
            moveTo(10.0f, 17.0f)
            lineToRelative(-4.0f, -4.0f)
            lineToRelative(1.41f, -1.41f)
            lineTo(10.0f, 14.17f)
            lineToRelative(6.59f, -6.59f)
            lineTo(18.0f, 9.0f)
            lineToRelative(-8.0f, 8.0f)
            close()
            moveTo(12.0f, 2.0f)
            curveTo(6.48f, 2.0f, 2.0f, 6.48f, 2.0f, 12.0f)
            reflectiveCurveToRelative(4.48f, 10.0f, 10.0f, 10.0f)
            reflectiveCurveToRelative(10.0f, -4.48f, 10.0f, -10.0f)
            reflectiveCurveTo(17.52f, 2.0f, 12.0f, 2.0f)
            close()
            moveTo(12.0f, 20.0f)
            curveToRelative(-4.41f, 0.0f, -8.0f, -3.59f, -8.0f, -8.0f)
            reflectiveCurveToRelative(3.59f, -8.0f, 8.0f, -8.0f)
            reflectiveCurveToRelative(8.0f, 3.59f, 8.0f, 8.0f)
            reflectiveCurveToRelative(-3.59f, 8.0f, -8.0f, 8.0f)
            close()
            moveTo(16.59f, 7.58f)
            lineTo(10.0f, 14.17f)
            lineToRelative(-2.59f, -2.58f)
            lineTo(6.0f, 13.0f)
            lineToRelative(4.0f, 4.0f)
            lineToRelative(8.0f, -8.0f)
            close()
        }.build()
    }

    val Checklist: ImageVector by lazy {
        ImageVector.Builder(
            name = "Checklist",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(22.0f, 7.0f)
            horizontalLineToRelative(-9.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(9.0f)
            verticalLineTo(7.0f)
            close()
            moveTo(22.0f, 15.0f)
            horizontalLineToRelative(-9.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(9.0f)
            verticalLineTo(15.0f)
            close()
            moveTo(5.54f, 11.0f)
            lineTo(2.0f, 7.46f)
            lineToRelative(1.41f, -1.41f)
            lineToRelative(2.12f, 2.12f)
            lineToRelative(4.24f, -4.24f)
            lineToRelative(1.41f, 1.41f)
            lineTo(5.54f, 11.0f)
            close()
            moveTo(5.54f, 19.0f)
            lineTo(2.0f, 15.46f)
            lineToRelative(1.41f, -1.41f)
            lineToRelative(2.12f, 2.12f)
            lineToRelative(4.24f, -4.24f)
            lineToRelative(1.41f, 1.41f)
            lineTo(5.54f, 19.0f)
            close()
        }.build()
    }

    val CleaningServices: ImageVector by lazy {
        ImageVector.Builder(
            name = "CleaningServices",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(11.0f, 3.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(8.0f)
            horizontalLineToRelative(-2.0f)
            close()
            moveTo(16.0f, 13.0f)
            horizontalLineTo(8.0f)
            curveToRelative(-1.65f, 0.0f, -3.0f, 1.35f, -3.0f, 3.0f)
            verticalLineToRelative(5.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(-3.0f)
            curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
            reflectiveCurveToRelative(1.0f, 0.45f, 1.0f, 1.0f)
            verticalLineToRelative(3.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(-3.0f)
            curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
            reflectiveCurveToRelative(1.0f, 0.45f, 1.0f, 1.0f)
            verticalLineToRelative(3.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(-3.0f)
            curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
            reflectiveCurveToRelative(1.0f, 0.45f, 1.0f, 1.0f)
            verticalLineToRelative(3.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(-5.0f)
            curveTo(19.0f, 14.35f, 17.65f, 13.0f, 16.0f, 13.0f)
            close()
            moveTo(16.0f, 11.0f)
            horizontalLineToRelative(-1.0f)
            verticalLineTo(3.0f)
            curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
            horizontalLineToRelative(-2.0f)
            curveTo(9.9f, 1.0f, 9.0f, 1.9f, 9.0f, 3.0f)
            verticalLineToRelative(8.0f)
            horizontalLineTo(8.0f)
            curveToRelative(-2.76f, 0.0f, -5.0f, 2.24f, -5.0f, 5.0f)
            verticalLineToRelative(7.0f)
            horizontalLineToRelative(18.0f)
            verticalLineToRelative(-7.0f)
            curveTo(21.0f, 13.24f, 18.76f, 11.0f, 16.0f, 11.0f)
            close()
            moveTo(11.0f, 3.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(8.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineTo(3.0f)
            close()
            moveTo(19.0f, 21.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(-3.0f)
            curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
            reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1.0f)
            verticalLineToRelative(3.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(-3.0f)
            curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
            reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1.0f)
            verticalLineToRelative(3.0f)
            horizontalLineTo(9.0f)
            verticalLineToRelative(-3.0f)
            curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
            reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1.0f)
            verticalLineToRelative(3.0f)
            horizontalLineTo(5.0f)
            verticalLineToRelative(-5.0f)
            curveToRelative(0.0f, -1.65f, 1.35f, -3.0f, 3.0f, -3.0f)
            horizontalLineToRelative(8.0f)
            curveToRelative(1.65f, 0.0f, 3.0f, 1.35f, 3.0f, 3.0f)
            verticalLineTo(21.0f)
            close()
        }.build()
    }

    val Clear: ImageVector by lazy {
        ImageVector.Builder(
            name = "Clear",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(19.0f, 6.41f)
            lineTo(17.59f, 5.0f)
            lineTo(12.0f, 10.59f)
            lineTo(6.41f, 5.0f)
            lineTo(5.0f, 6.41f)
            lineTo(10.59f, 12.0f)
            lineTo(5.0f, 17.59f)
            lineTo(6.41f, 19.0f)
            lineTo(12.0f, 13.41f)
            lineTo(17.59f, 19.0f)
            lineTo(19.0f, 17.59f)
            lineTo(13.41f, 12.0f)
            lineTo(19.0f, 6.41f)
            close()
        }.build()
    }

    val Close: ImageVector by lazy {
        ImageVector.Builder(
            name = "Close",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(19.0f, 6.41f)
            lineTo(17.59f, 5.0f)
            lineTo(12.0f, 10.59f)
            lineTo(6.41f, 5.0f)
            lineTo(5.0f, 6.41f)
            lineTo(10.59f, 12.0f)
            lineTo(5.0f, 17.59f)
            lineTo(6.41f, 19.0f)
            lineTo(12.0f, 13.41f)
            lineTo(17.59f, 19.0f)
            lineTo(19.0f, 17.59f)
            lineTo(13.41f, 12.0f)
            lineTo(19.0f, 6.41f)
            close()
        }.build()
    }

    val CloudDownload: ImageVector by lazy {
        ImageVector.Builder(
            name = "CloudDownload",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(19.21f, 12.04f)
            lineToRelative(-1.53f, -0.11f)
            lineToRelative(-0.3f, -1.5f)
            curveTo(16.88f, 7.86f, 14.62f, 6.0f, 12.0f, 6.0f)
            curveTo(9.94f, 6.0f, 8.08f, 7.14f, 7.12f, 8.96f)
            lineToRelative(-0.5f, 0.95f)
            lineToRelative(-1.07f, 0.11f)
            curveTo(3.53f, 10.24f, 2.0f, 11.95f, 2.0f, 14.0f)
            curveToRelative(0.0f, 2.21f, 1.79f, 4.0f, 4.0f, 4.0f)
            horizontalLineToRelative(13.0f)
            curveToRelative(1.65f, 0.0f, 3.0f, -1.35f, 3.0f, -3.0f)
            curveToRelative(0.0f, -1.55f, -1.22f, -2.86f, -2.79f, -2.96f)
            close()
            moveTo(12.0f, 17.0f)
            lineToRelative(-4.0f, -4.0f)
            horizontalLineToRelative(2.55f)
            verticalLineToRelative(-3.0f)
            horizontalLineToRelative(2.91f)
            verticalLineToRelative(3.0f)
            horizontalLineTo(16.0f)
            lineToRelative(-4.0f, 4.0f)
            close()
            moveTo(19.35f, 10.04f)
            curveTo(18.67f, 6.59f, 15.64f, 4.0f, 12.0f, 4.0f)
            curveTo(9.11f, 4.0f, 6.6f, 5.64f, 5.35f, 8.04f)
            curveTo(2.34f, 8.36f, 0.0f, 10.91f, 0.0f, 14.0f)
            curveToRelative(0.0f, 3.31f, 2.69f, 6.0f, 6.0f, 6.0f)
            horizontalLineToRelative(13.0f)
            curveToRelative(2.76f, 0.0f, 5.0f, -2.24f, 5.0f, -5.0f)
            curveToRelative(0.0f, -2.64f, -2.05f, -4.78f, -4.65f, -4.96f)
            close()
            moveTo(19.0f, 18.0f)
            lineTo(6.0f, 18.0f)
            curveToRelative(-2.21f, 0.0f, -4.0f, -1.79f, -4.0f, -4.0f)
            curveToRelative(0.0f, -2.05f, 1.53f, -3.76f, 3.56f, -3.97f)
            lineToRelative(1.07f, -0.11f)
            lineToRelative(0.5f, -0.95f)
            curveTo(8.08f, 7.14f, 9.94f, 6.0f, 12.0f, 6.0f)
            curveToRelative(2.62f, 0.0f, 4.88f, 1.86f, 5.39f, 4.43f)
            lineToRelative(0.3f, 1.5f)
            lineToRelative(1.53f, 0.11f)
            curveToRelative(1.56f, 0.1f, 2.78f, 1.41f, 2.78f, 2.96f)
            curveToRelative(0.0f, 1.65f, -1.35f, 3.0f, -3.0f, 3.0f)
            close()
            moveTo(13.45f, 10.0f)
            horizontalLineToRelative(-2.9f)
            verticalLineToRelative(3.0f)
            lineTo(8.0f, 13.0f)
            lineToRelative(4.0f, 4.0f)
            lineToRelative(4.0f, -4.0f)
            horizontalLineToRelative(-2.55f)
            close()
        }.build()
    }

    val ContentCopy: ImageVector by lazy {
        ImageVector.Builder(
            name = "ContentCopy",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(8.0f, 7.0f)
            horizontalLineToRelative(11.0f)
            verticalLineToRelative(14.0f)
            horizontalLineTo(8.0f)
            close()
            moveTo(16.0f, 1.0f)
            lineTo(4.0f, 1.0f)
            curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
            verticalLineToRelative(14.0f)
            horizontalLineToRelative(2.0f)
            lineTo(4.0f, 3.0f)
            horizontalLineToRelative(12.0f)
            lineTo(16.0f, 1.0f)
            close()
            moveTo(19.0f, 5.0f)
            lineTo(8.0f, 5.0f)
            curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
            verticalLineToRelative(14.0f)
            curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
            horizontalLineToRelative(11.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            lineTo(21.0f, 7.0f)
            curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
            close()
            moveTo(19.0f, 21.0f)
            lineTo(8.0f, 21.0f)
            lineTo(8.0f, 7.0f)
            horizontalLineToRelative(11.0f)
            verticalLineToRelative(14.0f)
            close()
        }.build()
    }

    val Delete: ImageVector by lazy {
        ImageVector.Builder(
            name = "Delete",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(8.0f, 9.0f)
            horizontalLineToRelative(8.0f)
            verticalLineToRelative(10.0f)
            horizontalLineTo(8.0f)
            close()
            moveTo(15.5f, 4.0f)
            lineToRelative(-1.0f, -1.0f)
            horizontalLineToRelative(-5.0f)
            lineToRelative(-1.0f, 1.0f)
            horizontalLineTo(5.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(14.0f)
            verticalLineTo(4.0f)
            close()
            moveTo(6.0f, 19.0f)
            curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
            horizontalLineToRelative(8.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            verticalLineTo(7.0f)
            horizontalLineTo(6.0f)
            verticalLineToRelative(12.0f)
            close()
            moveTo(8.0f, 9.0f)
            horizontalLineToRelative(8.0f)
            verticalLineToRelative(10.0f)
            horizontalLineTo(8.0f)
            verticalLineTo(9.0f)
            close()
        }.build()
    }

    val Description: ImageVector by lazy {
        ImageVector.Builder(
            name = "Description",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(13.0f, 4.0f)
            lineTo(6.0f, 4.0f)
            verticalLineToRelative(16.0f)
            horizontalLineToRelative(12.0f)
            lineTo(18.0f, 9.0f)
            horizontalLineToRelative(-5.0f)
            lineTo(13.0f, 4.0f)
            close()
            moveTo(16.0f, 18.0f)
            lineTo(8.0f, 18.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(8.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(16.0f, 12.0f)
            verticalLineToRelative(2.0f)
            lineTo(8.0f, 14.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(8.0f)
            close()
            moveTo(8.0f, 16.0f)
            horizontalLineToRelative(8.0f)
            verticalLineToRelative(2.0f)
            lineTo(8.0f, 18.0f)
            close()
            moveTo(8.0f, 12.0f)
            horizontalLineToRelative(8.0f)
            verticalLineToRelative(2.0f)
            lineTo(8.0f, 14.0f)
            close()
            moveTo(14.0f, 2.0f)
            lineTo(6.0f, 2.0f)
            curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
            verticalLineToRelative(16.0f)
            curveToRelative(0.0f, 1.1f, 0.89f, 2.0f, 1.99f, 2.0f)
            lineTo(18.0f, 22.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            lineTo(20.0f, 8.0f)
            lineToRelative(-6.0f, -6.0f)
            close()
            moveTo(18.0f, 20.0f)
            lineTo(6.0f, 20.0f)
            lineTo(6.0f, 4.0f)
            horizontalLineToRelative(7.0f)
            verticalLineToRelative(5.0f)
            horizontalLineToRelative(5.0f)
            verticalLineToRelative(11.0f)
            close()
        }.build()
    }

    val DeveloperBoard: ImageVector by lazy {
        ImageVector.Builder(
            name = "DeveloperBoard",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(4.0f, 19.0f)
            horizontalLineToRelative(14.0f)
            lineTo(18.0f, 5.0f)
            lineTo(4.0f, 5.0f)
            verticalLineToRelative(14.0f)
            close()
            moveTo(12.0f, 7.0f)
            horizontalLineToRelative(4.0f)
            verticalLineToRelative(3.0f)
            horizontalLineToRelative(-4.0f)
            lineTo(12.0f, 7.0f)
            close()
            moveTo(12.0f, 11.0f)
            horizontalLineToRelative(4.0f)
            verticalLineToRelative(6.0f)
            horizontalLineToRelative(-4.0f)
            verticalLineToRelative(-6.0f)
            close()
            moveTo(6.0f, 7.0f)
            horizontalLineToRelative(5.0f)
            verticalLineToRelative(5.0f)
            lineTo(6.0f, 12.0f)
            lineTo(6.0f, 7.0f)
            close()
            moveTo(6.0f, 13.0f)
            horizontalLineToRelative(5.0f)
            verticalLineToRelative(4.0f)
            lineTo(6.0f, 17.0f)
            verticalLineToRelative(-4.0f)
            close()
            moveTo(6.0f, 13.0f)
            horizontalLineToRelative(5.0f)
            verticalLineToRelative(4.0f)
            lineTo(6.0f, 17.0f)
            close()
            moveTo(6.0f, 7.0f)
            horizontalLineToRelative(5.0f)
            verticalLineToRelative(5.0f)
            lineTo(6.0f, 12.0f)
            close()
            moveTo(12.0f, 7.0f)
            horizontalLineToRelative(4.0f)
            verticalLineToRelative(3.0f)
            horizontalLineToRelative(-4.0f)
            close()
            moveTo(12.0f, 11.0f)
            horizontalLineToRelative(4.0f)
            verticalLineToRelative(6.0f)
            horizontalLineToRelative(-4.0f)
            close()
            moveTo(22.0f, 9.0f)
            lineTo(22.0f, 7.0f)
            horizontalLineToRelative(-2.0f)
            lineTo(20.0f, 5.0f)
            curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
            lineTo(4.0f, 3.0f)
            curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
            verticalLineToRelative(14.0f)
            curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
            horizontalLineToRelative(14.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(-2.0f)
            lineTo(20.0f, 9.0f)
            horizontalLineToRelative(2.0f)
            close()
            moveTo(18.0f, 19.0f)
            lineTo(4.0f, 19.0f)
            lineTo(4.0f, 5.0f)
            horizontalLineToRelative(14.0f)
            verticalLineToRelative(14.0f)
            close()
        }.build()
    }

    val Download: ImageVector by lazy {
        ImageVector.Builder(
            name = "Download",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(13.0f, 9.0f)
            verticalLineTo(5.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(6.0f)
            horizontalLineTo(9.83f)
            lineTo(12.0f, 13.17f)
            lineTo(14.17f, 11.0f)
            horizontalLineTo(13.0f)
            close()
            moveTo(15.0f, 9.0f)
            lineTo(15.0f, 3.0f)
            lineTo(9.0f, 3.0f)
            verticalLineToRelative(6.0f)
            lineTo(5.0f, 9.0f)
            lineToRelative(7.0f, 7.0f)
            lineToRelative(7.0f, -7.0f)
            horizontalLineToRelative(-4.0f)
            close()
            moveTo(12.0f, 13.17f)
            lineTo(9.83f, 11.0f)
            lineTo(11.0f, 11.0f)
            lineTo(11.0f, 5.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(6.0f)
            horizontalLineToRelative(1.17f)
            lineTo(12.0f, 13.17f)
            close()
            moveTo(5.0f, 18.0f)
            horizontalLineToRelative(14.0f)
            verticalLineToRelative(2.0f)
            lineTo(5.0f, 20.0f)
            close()
        }.build()
    }

    val Error: ImageVector by lazy {
        ImageVector.Builder(
            name = "Error",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(12.0f, 4.0f)
            curveToRelative(-4.42f, 0.0f, -8.0f, 3.58f, -8.0f, 8.0f)
            reflectiveCurveToRelative(3.58f, 8.0f, 8.0f, 8.0f)
            reflectiveCurveToRelative(8.0f, -3.58f, 8.0f, -8.0f)
            reflectiveCurveToRelative(-3.58f, -8.0f, -8.0f, -8.0f)
            close()
            moveTo(13.0f, 17.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(13.0f, 13.0f)
            horizontalLineToRelative(-2.0f)
            lineTo(11.0f, 7.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(6.0f)
            close()
            moveTo(11.99f, 2.0f)
            curveTo(6.47f, 2.0f, 2.0f, 6.48f, 2.0f, 12.0f)
            reflectiveCurveToRelative(4.47f, 10.0f, 9.99f, 10.0f)
            curveTo(17.52f, 22.0f, 22.0f, 17.52f, 22.0f, 12.0f)
            reflectiveCurveTo(17.52f, 2.0f, 11.99f, 2.0f)
            close()
            moveTo(12.0f, 20.0f)
            curveToRelative(-4.42f, 0.0f, -8.0f, -3.58f, -8.0f, -8.0f)
            reflectiveCurveToRelative(3.58f, -8.0f, 8.0f, -8.0f)
            reflectiveCurveToRelative(8.0f, 3.58f, 8.0f, 8.0f)
            reflectiveCurveToRelative(-3.58f, 8.0f, -8.0f, 8.0f)
            close()
            moveTo(11.0f, 15.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(-2.0f)
            close()
            moveTo(11.0f, 7.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(6.0f)
            horizontalLineToRelative(-2.0f)
            close()
        }.build()
    }

    val ExpandLess: ImageVector by lazy {
        ImageVector.Builder(
            name = "ExpandLess",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(12.0f, 8.0f)
            lineToRelative(-6.0f, 6.0f)
            lineToRelative(1.41f, 1.41f)
            lineTo(12.0f, 10.83f)
            lineToRelative(4.59f, 4.58f)
            lineTo(18.0f, 14.0f)
            lineToRelative(-6.0f, -6.0f)
            close()
        }.build()
    }

    val ExpandMore: ImageVector by lazy {
        ImageVector.Builder(
            name = "ExpandMore",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(16.59f, 8.59f)
            lineTo(12.0f, 13.17f)
            lineTo(7.41f, 8.59f)
            lineTo(6.0f, 10.0f)
            lineToRelative(6.0f, 6.0f)
            lineToRelative(6.0f, -6.0f)
            lineToRelative(-1.41f, -1.41f)
            close()
        }.build()
    }

    val FilterList: ImageVector by lazy {
        ImageVector.Builder(
            name = "FilterList",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(10.0f, 18.0f)
            horizontalLineToRelative(4.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(-4.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(3.0f, 6.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(18.0f)
            lineTo(21.0f, 6.0f)
            lineTo(3.0f, 6.0f)
            close()
            moveTo(6.0f, 13.0f)
            horizontalLineToRelative(12.0f)
            verticalLineToRelative(-2.0f)
            lineTo(6.0f, 11.0f)
            verticalLineToRelative(2.0f)
            close()
        }.build()
    }

    val Folder: ImageVector by lazy {
        ImageVector.Builder(
            name = "Folder",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(11.17f, 8.0f)
            lineToRelative(-0.58f, -0.59f)
            lineTo(9.17f, 6.0f)
            horizontalLineTo(4.0f)
            verticalLineToRelative(12.0f)
            horizontalLineToRelative(16.0f)
            verticalLineTo(8.0f)
            horizontalLineToRelative(-8.0f)
            close()
            moveTo(20.0f, 6.0f)
            horizontalLineToRelative(-8.0f)
            lineToRelative(-2.0f, -2.0f)
            lineTo(4.0f, 4.0f)
            curveToRelative(-1.1f, 0.0f, -1.99f, 0.9f, -1.99f, 2.0f)
            lineTo(2.0f, 18.0f)
            curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
            horizontalLineToRelative(16.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            lineTo(22.0f, 8.0f)
            curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
            close()
            moveTo(20.0f, 18.0f)
            lineTo(4.0f, 18.0f)
            lineTo(4.0f, 6.0f)
            horizontalLineToRelative(5.17f)
            lineToRelative(1.41f, 1.41f)
            lineToRelative(0.59f, 0.59f)
            lineTo(20.0f, 8.0f)
            verticalLineToRelative(10.0f)
            close()
        }.build()
    }

    val FolderOff: ImageVector by lazy {
        ImageVector.Builder(
            name = "FolderOff",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(15.17f, 18.0f)
            lineToRelative(-11.17f, -11.17f)
            lineToRelative(0.0f, 11.17f)
            close()
            moveTo(11.17f, 8.0f)
            lineToRelative(8.83f, 9.17f)
            lineToRelative(0.0f, -9.17f)
            close()
            moveTo(0.69f, 3.51f)
            lineToRelative(1.56f, 1.56f)
            curveTo(2.1f, 5.35f, 2.01f, 5.66f, 2.01f, 6.0f)
            lineTo(2.0f, 18.0f)
            curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
            horizontalLineToRelative(13.17f)
            lineToRelative(3.31f, 3.31f)
            lineToRelative(1.41f, -1.41f)
            lineTo(2.1f, 2.1f)
            lineTo(0.69f, 3.51f)
            close()
            moveTo(15.17f, 18.0f)
            horizontalLineTo(4.0f)
            verticalLineTo(6.83f)
            lineTo(15.17f, 18.0f)
            close()
            moveTo(20.0f, 6.0f)
            horizontalLineToRelative(-8.0f)
            lineToRelative(-2.0f, -2.0f)
            horizontalLineTo(7.17f)
            lineToRelative(4.0f, 4.0f)
            horizontalLineTo(20.0f)
            verticalLineToRelative(9.17f)
            lineToRelative(1.76f, 1.76f)
            curveTo(21.91f, 18.65f, 22.0f, 18.34f, 22.0f, 18.0f)
            verticalLineTo(8.0f)
            curveTo(22.0f, 6.9f, 21.1f, 6.0f, 20.0f, 6.0f)
            close()
        }.build()
    }

    val HourglassEmpty: ImageVector by lazy {
        ImageVector.Builder(
            name = "HourglassEmpty",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(18.0f, 2.0f)
            lineTo(6.0f, 2.0f)
            verticalLineToRelative(6.0f)
            horizontalLineToRelative(0.01f)
            lineTo(6.0f, 8.01f)
            lineTo(10.0f, 12.0f)
            lineToRelative(-4.0f, 4.0f)
            lineToRelative(0.01f, 0.01f)
            lineTo(6.0f, 16.01f)
            lineTo(6.0f, 22.0f)
            horizontalLineToRelative(12.0f)
            verticalLineToRelative(-5.99f)
            horizontalLineToRelative(-0.01f)
            lineTo(18.0f, 16.0f)
            lineToRelative(-4.0f, -4.0f)
            lineToRelative(4.0f, -3.99f)
            lineToRelative(-0.01f, -0.01f)
            lineTo(18.0f, 8.0f)
            lineTo(18.0f, 2.0f)
            close()
            moveTo(16.0f, 16.5f)
            lineTo(16.0f, 20.0f)
            lineTo(8.0f, 20.0f)
            verticalLineToRelative(-3.5f)
            lineToRelative(4.0f, -4.0f)
            lineToRelative(4.0f, 4.0f)
            close()
            moveTo(16.0f, 7.5f)
            lineToRelative(-4.0f, 4.0f)
            lineToRelative(-4.0f, -4.0f)
            lineTo(8.0f, 4.0f)
            horizontalLineToRelative(8.0f)
            verticalLineToRelative(3.5f)
            close()
        }.build()
    }

    val Info: ImageVector by lazy {
        ImageVector.Builder(
            name = "Info",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(12.0f, 4.0f)
            curveToRelative(-4.41f, 0.0f, -8.0f, 3.59f, -8.0f, 8.0f)
            reflectiveCurveToRelative(3.59f, 8.0f, 8.0f, 8.0f)
            reflectiveCurveToRelative(8.0f, -3.59f, 8.0f, -8.0f)
            reflectiveCurveToRelative(-3.59f, -8.0f, -8.0f, -8.0f)
            close()
            moveTo(13.0f, 17.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(-6.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(6.0f)
            close()
            moveTo(13.0f, 9.0f)
            horizontalLineToRelative(-2.0f)
            lineTo(11.0f, 7.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(11.0f, 7.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(-2.0f)
            close()
            moveTo(11.0f, 11.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(6.0f)
            horizontalLineToRelative(-2.0f)
            close()
            moveTo(12.0f, 2.0f)
            curveTo(6.48f, 2.0f, 2.0f, 6.48f, 2.0f, 12.0f)
            reflectiveCurveToRelative(4.48f, 10.0f, 10.0f, 10.0f)
            reflectiveCurveToRelative(10.0f, -4.48f, 10.0f, -10.0f)
            reflectiveCurveTo(17.52f, 2.0f, 12.0f, 2.0f)
            close()
            moveTo(12.0f, 20.0f)
            curveToRelative(-4.41f, 0.0f, -8.0f, -3.59f, -8.0f, -8.0f)
            reflectiveCurveToRelative(3.59f, -8.0f, 8.0f, -8.0f)
            reflectiveCurveToRelative(8.0f, 3.59f, 8.0f, 8.0f)
            reflectiveCurveToRelative(-3.59f, 8.0f, -8.0f, 8.0f)
            close()
        }.build()
    }

    val Keyboard: ImageVector by lazy {
        ImageVector.Builder(
            name = "Keyboard",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(4.0f, 17.0f)
            horizontalLineToRelative(16.0f)
            lineTo(20.0f, 7.0f)
            lineTo(4.0f, 7.0f)
            verticalLineToRelative(10.0f)
            close()
            moveTo(17.0f, 8.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(-2.0f)
            lineTo(17.0f, 8.0f)
            close()
            moveTo(17.0f, 11.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(-2.0f)
            close()
            moveTo(14.0f, 8.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(-2.0f)
            lineTo(14.0f, 8.0f)
            close()
            moveTo(14.0f, 11.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(-2.0f)
            close()
            moveTo(11.0f, 8.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(-2.0f)
            lineTo(11.0f, 8.0f)
            close()
            moveTo(11.0f, 11.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(-2.0f)
            close()
            moveTo(8.0f, 8.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            lineTo(8.0f, 10.0f)
            lineTo(8.0f, 8.0f)
            close()
            moveTo(8.0f, 11.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            lineTo(8.0f, 13.0f)
            verticalLineToRelative(-2.0f)
            close()
            moveTo(8.0f, 14.0f)
            horizontalLineToRelative(8.0f)
            verticalLineToRelative(2.0f)
            lineTo(8.0f, 16.0f)
            verticalLineToRelative(-2.0f)
            close()
            moveTo(5.0f, 8.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            lineTo(5.0f, 10.0f)
            lineTo(5.0f, 8.0f)
            close()
            moveTo(5.0f, 11.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            lineTo(5.0f, 13.0f)
            verticalLineToRelative(-2.0f)
            close()
            moveTo(20.0f, 5.0f)
            lineTo(4.0f, 5.0f)
            curveToRelative(-1.1f, 0.0f, -1.99f, 0.9f, -1.99f, 2.0f)
            lineTo(2.0f, 17.0f)
            curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
            horizontalLineToRelative(16.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            lineTo(22.0f, 7.0f)
            curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
            close()
            moveTo(20.0f, 17.0f)
            lineTo(4.0f, 17.0f)
            lineTo(4.0f, 7.0f)
            horizontalLineToRelative(16.0f)
            verticalLineToRelative(10.0f)
            close()
            moveTo(11.0f, 8.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(-2.0f)
            close()
            moveTo(11.0f, 11.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(-2.0f)
            close()
            moveTo(8.0f, 8.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            lineTo(8.0f, 10.0f)
            close()
            moveTo(8.0f, 11.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            lineTo(8.0f, 13.0f)
            close()
            moveTo(5.0f, 11.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            lineTo(5.0f, 13.0f)
            close()
            moveTo(5.0f, 8.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            lineTo(5.0f, 10.0f)
            close()
            moveTo(8.0f, 14.0f)
            horizontalLineToRelative(8.0f)
            verticalLineToRelative(2.0f)
            lineTo(8.0f, 16.0f)
            close()
            moveTo(14.0f, 11.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(-2.0f)
            close()
            moveTo(14.0f, 8.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(-2.0f)
            close()
            moveTo(17.0f, 11.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(-2.0f)
            close()
            moveTo(17.0f, 8.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(-2.0f)
            close()
        }.build()
    }

    val Launch: ImageVector by lazy {
        ImageVector.Builder(
            name = "Launch",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(19.0f, 19.0f)
            horizontalLineTo(5.0f)
            verticalLineTo(5.0f)
            horizontalLineToRelative(7.0f)
            verticalLineTo(3.0f)
            horizontalLineTo(5.0f)
            curveToRelative(-1.11f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
            verticalLineToRelative(14.0f)
            curveToRelative(0.0f, 1.1f, 0.89f, 2.0f, 2.0f, 2.0f)
            horizontalLineToRelative(14.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            verticalLineToRelative(-7.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(7.0f)
            close()
            moveTo(14.0f, 3.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(3.59f)
            lineToRelative(-9.83f, 9.83f)
            lineToRelative(1.41f, 1.41f)
            lineTo(19.0f, 6.41f)
            verticalLineTo(10.0f)
            horizontalLineToRelative(2.0f)
            verticalLineTo(3.0f)
            horizontalLineToRelative(-7.0f)
            close()
        }.build()
    }

    val Layers: ImageVector by lazy {
        ImageVector.Builder(
            name = "Layers",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(6.26f, 9.0f)
            lineTo(12.0f, 13.47f)
            lineTo(17.74f, 9.0f)
            lineTo(12.0f, 4.53f)
            close()
            moveTo(19.37f, 12.8f)
            lineToRelative(-7.38f, 5.74f)
            lineToRelative(-7.37f, -5.73f)
            lineTo(3.0f, 14.07f)
            lineToRelative(9.0f, 7.0f)
            lineToRelative(9.0f, -7.0f)
            close()
            moveTo(12.0f, 2.0f)
            lineTo(3.0f, 9.0f)
            lineToRelative(1.63f, 1.27f)
            lineTo(12.0f, 16.0f)
            lineToRelative(7.36f, -5.73f)
            lineTo(21.0f, 9.0f)
            lineToRelative(-9.0f, -7.0f)
            close()
            moveTo(12.0f, 13.47f)
            lineTo(6.26f, 9.0f)
            lineTo(12.0f, 4.53f)
            lineTo(17.74f, 9.0f)
            lineTo(12.0f, 13.47f)
            close()
        }.build()
    }

    val LocalOffer: ImageVector by lazy {
        ImageVector.Builder(
            name = "LocalOffer",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(11.0f, 4.0f)
            horizontalLineTo(4.0f)
            verticalLineToRelative(7.0f)
            lineToRelative(9.0f, 9.01f)
            lineTo(20.0f, 13.0f)
            lineToRelative(-9.0f, -9.0f)
            close()
            moveTo(6.5f, 8.0f)
            curveTo(5.67f, 8.0f, 5.0f, 7.33f, 5.0f, 6.5f)
            reflectiveCurveTo(5.67f, 5.0f, 6.5f, 5.0f)
            reflectiveCurveTo(8.0f, 5.67f, 8.0f, 6.5f)
            reflectiveCurveTo(7.33f, 8.0f, 6.5f, 8.0f)
            close()
            moveTo(12.41f, 2.58f)
            curveTo(12.05f, 2.22f, 11.55f, 2.0f, 11.0f, 2.0f)
            horizontalLineTo(4.0f)
            curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
            verticalLineToRelative(7.0f)
            curveToRelative(0.0f, 0.55f, 0.22f, 1.05f, 0.59f, 1.42f)
            lineToRelative(9.0f, 9.0f)
            curveToRelative(0.36f, 0.36f, 0.86f, 0.58f, 1.41f, 0.58f)
            reflectiveCurveToRelative(1.05f, -0.22f, 1.41f, -0.59f)
            lineToRelative(7.0f, -7.0f)
            curveToRelative(0.37f, -0.36f, 0.59f, -0.86f, 0.59f, -1.41f)
            reflectiveCurveToRelative(-0.23f, -1.06f, -0.59f, -1.42f)
            lineToRelative(-9.0f, -9.0f)
            close()
            moveTo(13.0f, 20.01f)
            lineTo(4.0f, 11.0f)
            verticalLineTo(4.0f)
            horizontalLineToRelative(7.0f)
            verticalLineToRelative(-0.01f)
            lineToRelative(9.0f, 9.0f)
            lineToRelative(-7.0f, 7.02f)
            close()
            moveTo(6.5f, 6.5f)
            moveToRelative(-1.5f, 0.0f)
            arcToRelative(1.5f, 1.5f, 0.0f, true, true, 3.0f, 0.0f)
            arcToRelative(1.5f, 1.5f, 0.0f, true, true, -3.0f, 0.0f)
        }.build()
    }

    val Memory: ImageVector by lazy {
        ImageVector.Builder(
            name = "Memory",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(7.0f, 17.0f)
            horizontalLineToRelative(10.0f)
            lineTo(17.0f, 7.0f)
            lineTo(7.0f, 7.0f)
            verticalLineToRelative(10.0f)
            close()
            moveTo(9.0f, 9.0f)
            horizontalLineToRelative(6.0f)
            verticalLineToRelative(6.0f)
            lineTo(9.0f, 15.0f)
            lineTo(9.0f, 9.0f)
            close()
            moveTo(21.0f, 11.0f)
            lineTo(21.0f, 9.0f)
            horizontalLineToRelative(-2.0f)
            lineTo(19.0f, 7.0f)
            curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
            horizontalLineToRelative(-2.0f)
            lineTo(15.0f, 3.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(-2.0f)
            lineTo(11.0f, 3.0f)
            lineTo(9.0f, 3.0f)
            verticalLineToRelative(2.0f)
            lineTo(7.0f, 5.0f)
            curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
            verticalLineToRelative(2.0f)
            lineTo(3.0f, 9.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            lineTo(3.0f, 13.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(2.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(2.0f)
            close()
            moveTo(17.0f, 17.0f)
            lineTo(7.0f, 17.0f)
            lineTo(7.0f, 7.0f)
            horizontalLineToRelative(10.0f)
            verticalLineToRelative(10.0f)
            close()
            moveTo(15.0f, 9.0f)
            lineTo(9.0f, 9.0f)
            verticalLineToRelative(6.0f)
            horizontalLineToRelative(6.0f)
            lineTo(15.0f, 9.0f)
            close()
            moveTo(13.0f, 13.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            close()
        }.build()
    }

    val ModeNight: ImageVector by lazy {
        ImageVector.Builder(
            name = "ModeNight",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(9.5f, 4.0f)
            curveTo(9.16f, 4.0f, 8.82f, 4.02f, 8.49f, 4.07f)
            curveTo(10.4f, 6.23f, 11.5f, 9.05f, 11.5f, 12.0f)
            reflectiveCurveToRelative(-1.1f, 5.77f, -3.01f, 7.93f)
            curveTo(8.82f, 19.98f, 9.16f, 20.0f, 9.5f, 20.0f)
            curveToRelative(4.41f, 0.0f, 8.0f, -3.59f, 8.0f, -8.0f)
            reflectiveCurveTo(13.91f, 4.0f, 9.5f, 4.0f)
            close()
            moveTo(9.5f, 2.0f)
            curveToRelative(-1.82f, 0.0f, -3.53f, 0.5f, -5.0f, 1.35f)
            curveToRelative(2.99f, 1.73f, 5.0f, 4.95f, 5.0f, 8.65f)
            reflectiveCurveToRelative(-2.01f, 6.92f, -5.0f, 8.65f)
            curveTo(5.97f, 21.5f, 7.68f, 22.0f, 9.5f, 22.0f)
            curveToRelative(5.52f, 0.0f, 10.0f, -4.48f, 10.0f, -10.0f)
            reflectiveCurveTo(15.02f, 2.0f, 9.5f, 2.0f)
            close()
            moveTo(9.5f, 20.0f)
            curveToRelative(-0.34f, 0.0f, -0.68f, -0.02f, -1.01f, -0.07f)
            curveToRelative(1.91f, -2.16f, 3.01f, -4.98f, 3.01f, -7.93f)
            reflectiveCurveToRelative(-1.1f, -5.77f, -3.01f, -7.93f)
            curveTo(8.82f, 4.02f, 9.16f, 4.0f, 9.5f, 4.0f)
            curveToRelative(4.41f, 0.0f, 8.0f, 3.59f, 8.0f, 8.0f)
            reflectiveCurveTo(13.91f, 20.0f, 9.5f, 20.0f)
            close()
        }.build()
    }

    val Monitor: ImageVector by lazy {
        ImageVector.Builder(
            name = "Monitor",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(20.0f, 3.0f)
            horizontalLineTo(4.0f)
            curveTo(2.9f, 3.0f, 2.0f, 3.9f, 2.0f, 5.0f)
            verticalLineToRelative(11.0f)
            curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
            horizontalLineToRelative(3.0f)
            lineToRelative(-1.0f, 1.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(12.0f)
            verticalLineToRelative(-2.0f)
            lineToRelative(-1.0f, -1.0f)
            horizontalLineToRelative(3.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            verticalLineTo(5.0f)
            curveTo(22.0f, 3.9f, 21.1f, 3.0f, 20.0f, 3.0f)
            close()
            moveTo(20.0f, 16.0f)
            horizontalLineTo(4.0f)
            verticalLineTo(5.0f)
            horizontalLineToRelative(16.0f)
            verticalLineTo(16.0f)
            close()
            moveTo(4.0f, 5.0f)
            horizontalLineToRelative(16.0f)
            verticalLineToRelative(11.0f)
            horizontalLineToRelative(-16.0f)
            close()
        }.build()
    }

    val OpenInNew: ImageVector by lazy {
        ImageVector.Builder(
            name = "OpenInNew",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = true
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(19.0f, 19.0f)
            horizontalLineTo(5.0f)
            verticalLineTo(5.0f)
            horizontalLineToRelative(7.0f)
            verticalLineTo(3.0f)
            horizontalLineTo(5.0f)
            curveToRelative(-1.11f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
            verticalLineToRelative(14.0f)
            curveToRelative(0.0f, 1.1f, 0.89f, 2.0f, 2.0f, 2.0f)
            horizontalLineToRelative(14.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            verticalLineToRelative(-7.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(7.0f)
            close()
            moveTo(14.0f, 3.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(3.59f)
            lineToRelative(-9.83f, 9.83f)
            lineToRelative(1.41f, 1.41f)
            lineTo(19.0f, 6.41f)
            verticalLineTo(10.0f)
            horizontalLineToRelative(2.0f)
            verticalLineTo(3.0f)
            horizontalLineToRelative(-7.0f)
            close()
        }.build()
    }

    val Refresh: ImageVector by lazy {
        ImageVector.Builder(
            name = "Refresh",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(17.65f, 6.35f)
            curveTo(16.2f, 4.9f, 14.21f, 4.0f, 12.0f, 4.0f)
            curveToRelative(-4.42f, 0.0f, -7.99f, 3.58f, -7.99f, 8.0f)
            reflectiveCurveToRelative(3.57f, 8.0f, 7.99f, 8.0f)
            curveToRelative(3.73f, 0.0f, 6.84f, -2.55f, 7.73f, -6.0f)
            horizontalLineToRelative(-2.08f)
            curveToRelative(-0.82f, 2.33f, -3.04f, 4.0f, -5.65f, 4.0f)
            curveToRelative(-3.31f, 0.0f, -6.0f, -2.69f, -6.0f, -6.0f)
            reflectiveCurveToRelative(2.69f, -6.0f, 6.0f, -6.0f)
            curveToRelative(1.66f, 0.0f, 3.14f, 0.69f, 4.22f, 1.78f)
            lineTo(13.0f, 11.0f)
            horizontalLineToRelative(7.0f)
            verticalLineTo(4.0f)
            lineToRelative(-2.35f, 2.35f)
            close()
        }.build()
    }

    val Search: ImageVector by lazy {
        ImageVector.Builder(
            name = "Search",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(15.5f, 14.0f)
            horizontalLineToRelative(-0.79f)
            lineToRelative(-0.28f, -0.27f)
            curveTo(15.41f, 12.59f, 16.0f, 11.11f, 16.0f, 9.5f)
            curveTo(16.0f, 5.91f, 13.09f, 3.0f, 9.5f, 3.0f)
            reflectiveCurveTo(3.0f, 5.91f, 3.0f, 9.5f)
            reflectiveCurveTo(5.91f, 16.0f, 9.5f, 16.0f)
            curveToRelative(1.61f, 0.0f, 3.09f, -0.59f, 4.23f, -1.57f)
            lineToRelative(0.27f, 0.28f)
            verticalLineToRelative(0.79f)
            lineToRelative(5.0f, 4.99f)
            lineTo(20.49f, 19.0f)
            lineToRelative(-4.99f, -5.0f)
            close()
            moveTo(9.5f, 14.0f)
            curveTo(7.01f, 14.0f, 5.0f, 11.99f, 5.0f, 9.5f)
            reflectiveCurveTo(7.01f, 5.0f, 9.5f, 5.0f)
            reflectiveCurveTo(14.0f, 7.01f, 14.0f, 9.5f)
            reflectiveCurveTo(11.99f, 14.0f, 9.5f, 14.0f)
            close()
        }.build()
    }

    val SearchOff: ImageVector by lazy {
        ImageVector.Builder(
            name = "SearchOff",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(15.5f, 14.0f)
            horizontalLineToRelative(-0.79f)
            lineToRelative(-0.28f, -0.27f)
            curveTo(15.41f, 12.59f, 16.0f, 11.11f, 16.0f, 9.5f)
            curveTo(16.0f, 5.91f, 13.09f, 3.0f, 9.5f, 3.0f)
            curveTo(6.08f, 3.0f, 3.28f, 5.64f, 3.03f, 9.0f)
            horizontalLineToRelative(2.02f)
            curveTo(5.3f, 6.75f, 7.18f, 5.0f, 9.5f, 5.0f)
            curveTo(11.99f, 5.0f, 14.0f, 7.01f, 14.0f, 9.5f)
            reflectiveCurveTo(11.99f, 14.0f, 9.5f, 14.0f)
            curveToRelative(-0.17f, 0.0f, -0.33f, -0.03f, -0.5f, -0.05f)
            verticalLineToRelative(2.02f)
            curveTo(9.17f, 15.99f, 9.33f, 16.0f, 9.5f, 16.0f)
            curveToRelative(1.61f, 0.0f, 3.09f, -0.59f, 4.23f, -1.57f)
            lineTo(14.0f, 14.71f)
            verticalLineToRelative(0.79f)
            lineToRelative(5.0f, 4.99f)
            lineTo(20.49f, 19.0f)
            lineTo(15.5f, 14.0f)
            close()
            moveTo(6.47f, 10.82f)
            lineToRelative(-2.47f, 2.47f)
            lineToRelative(-2.47f, -2.47f)
            lineToRelative(-0.71f, 0.71f)
            lineToRelative(2.47f, 2.47f)
            lineToRelative(-2.47f, 2.47f)
            lineToRelative(0.71f, 0.71f)
            lineToRelative(2.47f, -2.47f)
            lineToRelative(2.47f, 2.47f)
            lineToRelative(0.71f, -0.71f)
            lineToRelative(-2.47f, -2.47f)
            lineToRelative(2.47f, -2.47f)
            close()
        }.build()
    }

    val SelectAll: ImageVector by lazy {
        ImageVector.Builder(
            name = "SelectAll",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(3.0f, 5.0f)
            horizontalLineToRelative(2.0f)
            lineTo(5.0f, 3.0f)
            curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
            close()
            moveTo(3.0f, 13.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(-2.0f)
            lineTo(3.0f, 11.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(7.0f, 21.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(-2.0f)
            lineTo(7.0f, 19.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(3.0f, 9.0f)
            horizontalLineToRelative(2.0f)
            lineTo(5.0f, 7.0f)
            lineTo(3.0f, 7.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(13.0f, 3.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(2.0f)
            lineTo(13.0f, 3.0f)
            close()
            moveTo(19.0f, 3.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(2.0f)
            curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
            close()
            moveTo(5.0f, 21.0f)
            verticalLineToRelative(-2.0f)
            lineTo(3.0f, 19.0f)
            curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
            close()
            moveTo(3.0f, 17.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(-2.0f)
            lineTo(3.0f, 15.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(9.0f, 3.0f)
            lineTo(7.0f, 3.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(2.0f)
            lineTo(9.0f, 3.0f)
            close()
            moveTo(11.0f, 21.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(19.0f, 13.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(19.0f, 21.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(19.0f, 9.0f)
            horizontalLineToRelative(2.0f)
            lineTo(21.0f, 7.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(19.0f, 17.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(15.0f, 21.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(15.0f, 5.0f)
            horizontalLineToRelative(2.0f)
            lineTo(17.0f, 3.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(7.0f, 17.0f)
            horizontalLineToRelative(10.0f)
            lineTo(17.0f, 7.0f)
            lineTo(7.0f, 7.0f)
            verticalLineToRelative(10.0f)
            close()
            moveTo(9.0f, 9.0f)
            horizontalLineToRelative(6.0f)
            verticalLineToRelative(6.0f)
            lineTo(9.0f, 15.0f)
            lineTo(9.0f, 9.0f)
            close()
        }.build()
    }

    val Sensors: ImageVector by lazy {
        ImageVector.Builder(
            name = "Sensors",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(7.76f, 16.24f)
            curveTo(6.67f, 15.16f, 6.0f, 13.66f, 6.0f, 12.0f)
            reflectiveCurveToRelative(0.67f, -3.16f, 1.76f, -4.24f)
            lineToRelative(1.42f, 1.42f)
            curveTo(8.45f, 9.9f, 8.0f, 10.9f, 8.0f, 12.0f)
            curveToRelative(0.0f, 1.1f, 0.45f, 2.1f, 1.17f, 2.83f)
            lineTo(7.76f, 16.24f)
            close()
            moveTo(16.24f, 16.24f)
            curveTo(17.33f, 15.16f, 18.0f, 13.66f, 18.0f, 12.0f)
            reflectiveCurveToRelative(-0.67f, -3.16f, -1.76f, -4.24f)
            lineToRelative(-1.42f, 1.42f)
            curveTo(15.55f, 9.9f, 16.0f, 10.9f, 16.0f, 12.0f)
            curveToRelative(0.0f, 1.1f, -0.45f, 2.1f, -1.17f, 2.83f)
            lineTo(16.24f, 16.24f)
            close()
            moveTo(12.0f, 10.0f)
            curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
            reflectiveCurveToRelative(0.9f, 2.0f, 2.0f, 2.0f)
            reflectiveCurveToRelative(2.0f, -0.9f, 2.0f, -2.0f)
            reflectiveCurveTo(13.1f, 10.0f, 12.0f, 10.0f)
            close()
            moveTo(20.0f, 12.0f)
            curveToRelative(0.0f, 2.21f, -0.9f, 4.21f, -2.35f, 5.65f)
            lineToRelative(1.42f, 1.42f)
            curveTo(20.88f, 17.26f, 22.0f, 14.76f, 22.0f, 12.0f)
            reflectiveCurveToRelative(-1.12f, -5.26f, -2.93f, -7.07f)
            lineToRelative(-1.42f, 1.42f)
            curveTo(19.1f, 7.79f, 20.0f, 9.79f, 20.0f, 12.0f)
            close()
            moveTo(6.35f, 6.35f)
            lineTo(4.93f, 4.93f)
            curveTo(3.12f, 6.74f, 2.0f, 9.24f, 2.0f, 12.0f)
            reflectiveCurveToRelative(1.12f, 5.26f, 2.93f, 7.07f)
            lineToRelative(1.42f, -1.42f)
            curveTo(4.9f, 16.21f, 4.0f, 14.21f, 4.0f, 12.0f)
            reflectiveCurveTo(4.9f, 7.79f, 6.35f, 6.35f)
            close()
        }.build()
    }

    val Shield: ImageVector by lazy {
        ImageVector.Builder(
            name = "Shield",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(6.0f, 6.39f)
            verticalLineToRelative(4.7f)
            curveToRelative(0.0f, 4.0f, 2.55f, 7.7f, 6.0f, 8.83f)
            curveToRelative(3.45f, -1.13f, 6.0f, -4.82f, 6.0f, -8.83f)
            verticalLineToRelative(-4.7f)
            lineToRelative(-6.0f, -2.25f)
            lineTo(6.0f, 6.39f)
            close()
            moveTo(12.0f, 2.0f)
            lineTo(4.0f, 5.0f)
            verticalLineToRelative(6.09f)
            curveToRelative(0.0f, 5.05f, 3.41f, 9.76f, 8.0f, 10.91f)
            curveToRelative(4.59f, -1.15f, 8.0f, -5.86f, 8.0f, -10.91f)
            verticalLineTo(5.0f)
            lineTo(12.0f, 2.0f)
            close()
            moveTo(18.0f, 11.09f)
            curveToRelative(0.0f, 4.0f, -2.55f, 7.7f, -6.0f, 8.83f)
            curveToRelative(-3.45f, -1.13f, -6.0f, -4.82f, -6.0f, -8.83f)
            verticalLineToRelative(-4.7f)
            lineToRelative(6.0f, -2.25f)
            lineToRelative(6.0f, 2.25f)
            verticalLineTo(11.09f)
            close()
        }.build()
    }

    val Sort: ImageVector by lazy {
        ImageVector.Builder(
            name = "Sort",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(3.0f, 18.0f)
            horizontalLineToRelative(6.0f)
            verticalLineToRelative(-2.0f)
            lineTo(3.0f, 16.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(3.0f, 6.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(18.0f)
            lineTo(21.0f, 6.0f)
            lineTo(3.0f, 6.0f)
            close()
            moveTo(3.0f, 13.0f)
            horizontalLineToRelative(12.0f)
            verticalLineToRelative(-2.0f)
            lineTo(3.0f, 11.0f)
            verticalLineToRelative(2.0f)
            close()
        }.build()
    }

    val Speed: ImageVector by lazy {
        ImageVector.Builder(
            name = "Speed",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(20.38f, 8.57f)
            lineToRelative(-1.23f, 1.85f)
            arcToRelative(8.0f, 8.0f, 0.0f, false, true, -0.22f, 7.58f)
            horizontalLineTo(5.07f)
            arcTo(8.0f, 8.0f, 0.0f, false, true, 15.58f, 6.85f)
            lineToRelative(1.85f, -1.23f)
            arcTo(10.0f, 10.0f, 0.0f, false, false, 3.35f, 19.0f)
            arcToRelative(2.0f, 2.0f, 0.0f, false, false, 1.72f, 1.0f)
            horizontalLineToRelative(13.85f)
            arcToRelative(2.0f, 2.0f, 0.0f, false, false, 1.74f, -1.0f)
            arcToRelative(10.0f, 10.0f, 0.0f, false, false, -0.27f, -10.44f)
            close()
            moveTo(10.59f, 15.41f)
            arcToRelative(2.0f, 2.0f, 0.0f, false, false, 2.83f, 0.0f)
            lineToRelative(5.66f, -8.49f)
            lineToRelative(-8.49f, 5.66f)
            arcToRelative(2.0f, 2.0f, 0.0f, false, false, 0.0f, 2.83f)
            close()
        }.build()
    }

    val Storage: ImageVector by lazy {
        ImageVector.Builder(
            name = "Storage",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(2.0f, 20.0f)
            horizontalLineToRelative(20.0f)
            verticalLineToRelative(-4.0f)
            lineTo(2.0f, 16.0f)
            verticalLineToRelative(4.0f)
            close()
            moveTo(4.0f, 17.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            lineTo(4.0f, 19.0f)
            verticalLineToRelative(-2.0f)
            close()
            moveTo(2.0f, 4.0f)
            verticalLineToRelative(4.0f)
            horizontalLineToRelative(20.0f)
            lineTo(22.0f, 4.0f)
            lineTo(2.0f, 4.0f)
            close()
            moveTo(6.0f, 7.0f)
            lineTo(4.0f, 7.0f)
            lineTo(4.0f, 5.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(2.0f, 14.0f)
            horizontalLineToRelative(20.0f)
            verticalLineToRelative(-4.0f)
            lineTo(2.0f, 10.0f)
            verticalLineToRelative(4.0f)
            close()
            moveTo(4.0f, 11.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            lineTo(4.0f, 13.0f)
            verticalLineToRelative(-2.0f)
            close()
        }.build()
    }

    val Sync: ImageVector by lazy {
        ImageVector.Builder(
            name = "Sync",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(12.01f, 4.0f)
            lineTo(12.01f, 1.0f)
            lineToRelative(-4.0f, 4.0f)
            lineToRelative(4.0f, 4.0f)
            lineTo(12.01f, 6.0f)
            curveToRelative(3.31f, 0.0f, 6.0f, 2.69f, 6.0f, 6.0f)
            curveToRelative(0.0f, 1.01f, -0.25f, 1.97f, -0.7f, 2.8f)
            lineToRelative(1.46f, 1.46f)
            curveToRelative(0.78f, -1.23f, 1.24f, -2.69f, 1.24f, -4.26f)
            curveToRelative(0.0f, -4.42f, -3.58f, -8.0f, -8.0f, -8.0f)
            close()
            moveTo(12.01f, 18.0f)
            curveToRelative(-3.31f, 0.0f, -6.0f, -2.69f, -6.0f, -6.0f)
            curveToRelative(0.0f, -1.01f, 0.25f, -1.97f, 0.7f, -2.8f)
            lineTo(5.25f, 7.74f)
            curveTo(4.47f, 8.97f, 4.01f, 10.43f, 4.01f, 12.0f)
            curveToRelative(0.0f, 4.42f, 3.58f, 8.0f, 8.0f, 8.0f)
            verticalLineToRelative(3.0f)
            lineToRelative(4.0f, -4.0f)
            lineToRelative(-4.0f, -4.0f)
            verticalLineToRelative(3.0f)
            close()
        }.build()
    }

    val SystemUpdateAlt: ImageVector by lazy {
        ImageVector.Builder(
            name = "SystemUpdateAlt",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(12.0f, 16.0f)
            lineToRelative(4.0f, -4.0f)
            horizontalLineToRelative(-3.0f)
            lineTo(13.0f, 3.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(9.0f)
            lineTo(8.0f, 12.0f)
            lineToRelative(4.0f, 4.0f)
            close()
            moveTo(21.0f, 3.0f)
            horizontalLineToRelative(-6.0f)
            verticalLineToRelative(1.99f)
            horizontalLineToRelative(6.0f)
            verticalLineToRelative(14.03f)
            lineTo(3.0f, 19.02f)
            lineTo(3.0f, 4.99f)
            horizontalLineToRelative(6.0f)
            lineTo(9.0f, 3.0f)
            lineTo(3.0f, 3.0f)
            curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
            verticalLineToRelative(14.0f)
            curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
            horizontalLineToRelative(18.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            lineTo(23.0f, 5.0f)
            curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
            close()
        }.build()
    }

    val Tune: ImageVector by lazy {
        ImageVector.Builder(
            name = "Tune",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(3.0f, 5.0f)
            horizontalLineToRelative(10.0f)
            verticalLineToRelative(2.0f)
            lineTo(3.0f, 7.0f)
            close()
            moveTo(7.0f, 11.0f)
            lineTo(3.0f, 11.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(4.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(2.0f)
            lineTo(9.0f, 9.0f)
            lineTo(7.0f, 9.0f)
            close()
            moveTo(13.0f, 15.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(6.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(8.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(-8.0f)
            close()
            moveTo(3.0f, 17.0f)
            horizontalLineToRelative(6.0f)
            verticalLineToRelative(2.0f)
            lineTo(3.0f, 19.0f)
            close()
            moveTo(11.0f, 11.0f)
            horizontalLineToRelative(10.0f)
            verticalLineToRelative(2.0f)
            lineTo(11.0f, 13.0f)
            close()
            moveTo(17.0f, 3.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(6.0f)
            horizontalLineToRelative(2.0f)
            lineTo(17.0f, 7.0f)
            horizontalLineToRelative(4.0f)
            lineTo(21.0f, 5.0f)
            horizontalLineToRelative(-4.0f)
            close()
        }.build()
    }

    val VideogameAsset: ImageVector by lazy {
        ImageVector.Builder(
            name = "VideogameAsset",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(3.0f, 16.0f)
            horizontalLineToRelative(18.0f)
            lineTo(21.0f, 8.0f)
            lineTo(3.0f, 8.0f)
            verticalLineToRelative(8.0f)
            close()
            moveTo(18.5f, 9.0f)
            curveToRelative(0.83f, 0.0f, 1.5f, 0.67f, 1.5f, 1.5f)
            reflectiveCurveToRelative(-0.67f, 1.5f, -1.5f, 1.5f)
            reflectiveCurveToRelative(-1.5f, -0.67f, -1.5f, -1.5f)
            reflectiveCurveToRelative(0.67f, -1.5f, 1.5f, -1.5f)
            close()
            moveTo(14.5f, 12.0f)
            curveToRelative(0.83f, 0.0f, 1.5f, 0.67f, 1.5f, 1.5f)
            reflectiveCurveToRelative(-0.67f, 1.5f, -1.5f, 1.5f)
            reflectiveCurveToRelative(-1.5f, -0.67f, -1.5f, -1.5f)
            reflectiveCurveToRelative(0.67f, -1.5f, 1.5f, -1.5f)
            close()
            moveTo(4.0f, 11.0f)
            horizontalLineToRelative(2.0f)
            lineTo(6.0f, 9.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            lineTo(8.0f, 13.0f)
            verticalLineToRelative(2.0f)
            lineTo(6.0f, 15.0f)
            verticalLineToRelative(-2.0f)
            lineTo(4.0f, 13.0f)
            verticalLineToRelative(-2.0f)
            close()
            moveTo(21.0f, 6.0f)
            lineTo(3.0f, 6.0f)
            curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
            verticalLineToRelative(8.0f)
            curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
            horizontalLineToRelative(18.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            lineTo(23.0f, 8.0f)
            curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
            close()
            moveTo(21.0f, 16.0f)
            lineTo(3.0f, 16.0f)
            lineTo(3.0f, 8.0f)
            horizontalLineToRelative(18.0f)
            verticalLineToRelative(8.0f)
            close()
            moveTo(6.0f, 15.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(-2.0f)
            lineTo(8.0f, 11.0f)
            lineTo(8.0f, 9.0f)
            lineTo(6.0f, 9.0f)
            verticalLineToRelative(2.0f)
            lineTo(4.0f, 11.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(2.0f)
            close()
            moveTo(14.5f, 13.5f)
            moveToRelative(-1.5f, 0.0f)
            arcToRelative(1.5f, 1.5f, 0.0f, true, true, 3.0f, 0.0f)
            arcToRelative(1.5f, 1.5f, 0.0f, true, true, -3.0f, 0.0f)
            moveTo(18.5f, 10.5f)
            moveToRelative(-1.5f, 0.0f)
            arcToRelative(1.5f, 1.5f, 0.0f, true, true, 3.0f, 0.0f)
            arcToRelative(1.5f, 1.5f, 0.0f, true, true, -3.0f, 0.0f)
        }.build()
    }

    val VolumeUp: ImageVector by lazy {
        ImageVector.Builder(
            name = "VolumeUp",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(5.0f, 13.0f)
            horizontalLineToRelative(2.83f)
            lineTo(10.0f, 15.17f)
            verticalLineTo(8.83f)
            lineTo(7.83f, 11.0f)
            horizontalLineTo(5.0f)
            close()
            moveTo(3.0f, 9.0f)
            verticalLineToRelative(6.0f)
            horizontalLineToRelative(4.0f)
            lineToRelative(5.0f, 5.0f)
            lineTo(12.0f, 4.0f)
            lineTo(7.0f, 9.0f)
            lineTo(3.0f, 9.0f)
            close()
            moveTo(10.0f, 8.83f)
            verticalLineToRelative(6.34f)
            lineTo(7.83f, 13.0f)
            lineTo(5.0f, 13.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(2.83f)
            lineTo(10.0f, 8.83f)
            close()
            moveTo(14.0f, 7.97f)
            verticalLineToRelative(8.05f)
            curveToRelative(1.48f, -0.73f, 2.5f, -2.25f, 2.5f, -4.02f)
            curveToRelative(0.0f, -1.77f, -1.02f, -3.29f, -2.5f, -4.03f)
            close()
            moveTo(14.0f, 3.23f)
            verticalLineToRelative(2.06f)
            curveToRelative(2.89f, 0.86f, 5.0f, 3.54f, 5.0f, 6.71f)
            reflectiveCurveToRelative(-2.11f, 5.85f, -5.0f, 6.71f)
            verticalLineToRelative(2.06f)
            curveToRelative(4.01f, -0.91f, 7.0f, -4.49f, 7.0f, -8.77f)
            curveToRelative(0.0f, -4.28f, -2.99f, -7.86f, -7.0f, -8.77f)
            close()
        }.build()
    }

    val Warning: ImageVector by lazy {
        ImageVector.Builder(
            name = "Warning",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(4.47f, 19.0f)
            horizontalLineToRelative(15.06f)
            lineTo(12.0f, 5.99f)
            lineTo(4.47f, 19.0f)
            close()
            moveTo(13.0f, 18.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(13.0f, 14.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(-4.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(4.0f)
            close()
            moveTo(1.0f, 21.0f)
            horizontalLineToRelative(22.0f)
            lineTo(12.0f, 2.0f)
            lineTo(1.0f, 21.0f)
            close()
            moveTo(4.47f, 19.0f)
            lineTo(12.0f, 5.99f)
            lineTo(19.53f, 19.0f)
            lineTo(4.47f, 19.0f)
            close()
            moveTo(11.0f, 16.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(-2.0f)
            close()
            moveTo(11.0f, 10.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(4.0f)
            horizontalLineToRelative(-2.0f)
            close()
        }.build()
    }

    val WbSunny: ImageVector by lazy {
        ImageVector.Builder(
            name = "WbSunny",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(12.0f, 7.5f)
            curveToRelative(-2.21f, 0.0f, -4.0f, 1.79f, -4.0f, 4.0f)
            reflectiveCurveToRelative(1.79f, 4.0f, 4.0f, 4.0f)
            reflectiveCurveToRelative(4.0f, -1.79f, 4.0f, -4.0f)
            reflectiveCurveToRelative(-1.79f, -4.0f, -4.0f, -4.0f)
            close()
            moveTo(5.34f, 6.25f)
            lineToRelative(1.42f, -1.41f)
            lineToRelative(-1.8f, -1.79f)
            lineToRelative(-1.41f, 1.41f)
            close()
            moveTo(1.0f, 10.5f)
            horizontalLineToRelative(3.0f)
            verticalLineToRelative(2.0f)
            lineTo(1.0f, 12.5f)
            close()
            moveTo(11.0f, 0.55f)
            horizontalLineToRelative(2.0f)
            lineTo(13.0f, 3.5f)
            horizontalLineToRelative(-2.0f)
            close()
            moveTo(18.66f, 6.255f)
            lineToRelative(-1.41f, -1.407f)
            lineToRelative(1.79f, -1.79f)
            lineToRelative(1.406f, 1.41f)
            close()
            moveTo(17.24f, 18.16f)
            lineToRelative(1.79f, 1.8f)
            lineToRelative(1.41f, -1.41f)
            lineToRelative(-1.8f, -1.79f)
            close()
            moveTo(20.0f, 10.5f)
            horizontalLineToRelative(3.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(-3.0f)
            close()
            moveTo(12.0f, 5.5f)
            curveToRelative(-3.31f, 0.0f, -6.0f, 2.69f, -6.0f, 6.0f)
            reflectiveCurveToRelative(2.69f, 6.0f, 6.0f, 6.0f)
            reflectiveCurveToRelative(6.0f, -2.69f, 6.0f, -6.0f)
            reflectiveCurveToRelative(-2.69f, -6.0f, -6.0f, -6.0f)
            close()
            moveTo(12.0f, 15.5f)
            curveToRelative(-2.21f, 0.0f, -4.0f, -1.79f, -4.0f, -4.0f)
            reflectiveCurveToRelative(1.79f, -4.0f, 4.0f, -4.0f)
            reflectiveCurveToRelative(4.0f, 1.79f, 4.0f, 4.0f)
            reflectiveCurveToRelative(-1.79f, 4.0f, -4.0f, 4.0f)
            close()
            moveTo(11.0f, 19.5f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.95f)
            horizontalLineToRelative(-2.0f)
            close()
            moveTo(3.55f, 18.54f)
            lineToRelative(1.41f, 1.41f)
            lineToRelative(1.79f, -1.8f)
            lineToRelative(-1.41f, -1.41f)
            close()
        }.build()
    }

    val Wifi: ImageVector by lazy {
        ImageVector.Builder(
            name = "Wifi",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.Black)) {
            moveTo(1.0f, 9.0f)
            lineToRelative(2.0f, 2.0f)
            curveToRelative(4.97f, -4.97f, 13.03f, -4.97f, 18.0f, 0.0f)
            lineToRelative(2.0f, -2.0f)
            curveTo(16.93f, 2.93f, 7.08f, 2.93f, 1.0f, 9.0f)
            close()
            moveTo(9.0f, 17.0f)
            lineToRelative(3.0f, 3.0f)
            lineToRelative(3.0f, -3.0f)
            curveToRelative(-1.65f, -1.66f, -4.34f, -1.66f, -6.0f, 0.0f)
            close()
            moveTo(5.0f, 13.0f)
            lineToRelative(2.0f, 2.0f)
            curveToRelative(2.76f, -2.76f, 7.24f, -2.76f, 10.0f, 0.0f)
            lineToRelative(2.0f, -2.0f)
            curveTo(15.14f, 9.14f, 8.87f, 9.14f, 5.0f, 13.0f)
            close()
        }.build()
    }
}
