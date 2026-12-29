/*
 * Vanguards Launcher (based on Zalith Launcher 2)
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.movtery.zalithlauncher.game.control

import androidx.compose.ui.graphics.Color
import com.movtery.inputmap.keycodes.ControlEventKeycode
import com.movtery.inputmap.keycodes.LwjglGlfwKeycode
import com.movtery.layer_controller.data.ButtonPosition
import com.movtery.layer_controller.data.ButtonShape
import com.movtery.layer_controller.data.ButtonSize
import com.movtery.layer_controller.data.ButtonStyle
import com.movtery.layer_controller.data.DefaultDirectionEvents
import com.movtery.layer_controller.data.DefaultLockEvents
import com.movtery.layer_controller.data.JoystickData
import com.movtery.layer_controller.data.JoystickStyle
import com.movtery.layer_controller.data.JoystickTriggerMode
import com.movtery.layer_controller.data.MIN_SIZE_DP
import com.movtery.layer_controller.data.NormalData
import com.movtery.layer_controller.data.VisibilityType
import com.movtery.layer_controller.data.lang.createTranslatable
import com.movtery.layer_controller.event.ClickEvent
import com.movtery.layer_controller.layout.ControlLayer
import com.movtery.layer_controller.layout.ControlLayout
import java.util.UUID
import com.movtery.zalithlauncher.ui.control.event.LAUNCHER_EVENT_SCROLL_DOWN
import com.movtery.zalithlauncher.ui.control.event.LAUNCHER_EVENT_SCROLL_UP
import com.movtery.zalithlauncher.ui.control.event.LAUNCHER_EVENT_SWITCH_IME
import com.movtery.zalithlauncher.ui.control.event.LAUNCHER_EVENT_SWITCH_MENU
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Automatically converts PojavLauncher / Zalith 1 / Amethyst custom control JSON layouts
 * (which do not have the "editorVersion" field) into native Vanguards ControlLayout format.
 */
object PojavControlConverter {
    private const val TARGET_EDITOR_VERSION = 12

    // Canonical landscape reference viewport (dp-based proportions) for evaluating dynamicX/Y
    private const val REF_SCREEN_WIDTH = 915.0
    private const val REF_SCREEN_HEIGHT = 412.0
    private const val REF_DP_PX = 1.0
    private const val REF_MARGIN = 2.0

    private fun randomUUID(length: Int = 12): String =
        UUID.randomUUID().toString().replace("-", "").take(length)

    private fun getAButtonUUID(): String =
        UUID.randomUUID().toString().replace("-", "").take(16)

    // PojavLauncher special button keycodes
    private const val SPECIALBTN_KEYBOARD = -1
    private const val SPECIALBTN_TOGGLECTRL = -2
    private const val SPECIALBTN_MOUSEPRI = -3
    private const val SPECIALBTN_MOUSESEC = -4
    private const val SPECIALBTN_VIRTUALMOUSE = -5
    private const val SPECIALBTN_MOUSEMID = -6
    private const val SPECIALBTN_SCROLLUP = -7
    private const val SPECIALBTN_SCROLLDOWN = -8
    private const val SPECIALBTN_MENU = -9

    private val lenientJson = Json { ignoreUnknownKeys = true }

    private val glfwCodeToEvent: Map<Int, String> = mapOf(
        LwjglGlfwKeycode.GLFW_KEY_SPACE.toInt() to ControlEventKeycode.GLFW_KEY_SPACE,
        LwjglGlfwKeycode.GLFW_KEY_APOSTROPHE.toInt() to ControlEventKeycode.GLFW_KEY_APOSTROPHE,
        LwjglGlfwKeycode.GLFW_KEY_COMMA.toInt() to ControlEventKeycode.GLFW_KEY_COMMA,
        LwjglGlfwKeycode.GLFW_KEY_MINUS.toInt() to ControlEventKeycode.GLFW_KEY_MINUS,
        LwjglGlfwKeycode.GLFW_KEY_PERIOD.toInt() to ControlEventKeycode.GLFW_KEY_PERIOD,
        LwjglGlfwKeycode.GLFW_KEY_SLASH.toInt() to ControlEventKeycode.GLFW_KEY_SLASH,
        LwjglGlfwKeycode.GLFW_KEY_0.toInt() to ControlEventKeycode.GLFW_KEY_0,
        LwjglGlfwKeycode.GLFW_KEY_1.toInt() to ControlEventKeycode.GLFW_KEY_1,
        LwjglGlfwKeycode.GLFW_KEY_2.toInt() to ControlEventKeycode.GLFW_KEY_2,
        LwjglGlfwKeycode.GLFW_KEY_3.toInt() to ControlEventKeycode.GLFW_KEY_3,
        LwjglGlfwKeycode.GLFW_KEY_4.toInt() to ControlEventKeycode.GLFW_KEY_4,
        LwjglGlfwKeycode.GLFW_KEY_5.toInt() to ControlEventKeycode.GLFW_KEY_5,
        LwjglGlfwKeycode.GLFW_KEY_6.toInt() to ControlEventKeycode.GLFW_KEY_6,
        LwjglGlfwKeycode.GLFW_KEY_7.toInt() to ControlEventKeycode.GLFW_KEY_7,
        LwjglGlfwKeycode.GLFW_KEY_8.toInt() to ControlEventKeycode.GLFW_KEY_8,
        LwjglGlfwKeycode.GLFW_KEY_9.toInt() to ControlEventKeycode.GLFW_KEY_9,
        LwjglGlfwKeycode.GLFW_KEY_SEMICOLON.toInt() to ControlEventKeycode.GLFW_KEY_SEMICOLON,
        LwjglGlfwKeycode.GLFW_KEY_EQUAL.toInt() to ControlEventKeycode.GLFW_KEY_EQUAL,
        LwjglGlfwKeycode.GLFW_KEY_A.toInt() to ControlEventKeycode.GLFW_KEY_A,
        LwjglGlfwKeycode.GLFW_KEY_B.toInt() to ControlEventKeycode.GLFW_KEY_B,
        LwjglGlfwKeycode.GLFW_KEY_C.toInt() to ControlEventKeycode.GLFW_KEY_C,
        LwjglGlfwKeycode.GLFW_KEY_D.toInt() to ControlEventKeycode.GLFW_KEY_D,
        LwjglGlfwKeycode.GLFW_KEY_E.toInt() to ControlEventKeycode.GLFW_KEY_E,
        LwjglGlfwKeycode.GLFW_KEY_F.toInt() to ControlEventKeycode.GLFW_KEY_F,
        LwjglGlfwKeycode.GLFW_KEY_G.toInt() to ControlEventKeycode.GLFW_KEY_G,
        LwjglGlfwKeycode.GLFW_KEY_H.toInt() to ControlEventKeycode.GLFW_KEY_H,
        LwjglGlfwKeycode.GLFW_KEY_I.toInt() to ControlEventKeycode.GLFW_KEY_I,
        LwjglGlfwKeycode.GLFW_KEY_J.toInt() to ControlEventKeycode.GLFW_KEY_J,
        LwjglGlfwKeycode.GLFW_KEY_K.toInt() to ControlEventKeycode.GLFW_KEY_K,
        LwjglGlfwKeycode.GLFW_KEY_L.toInt() to ControlEventKeycode.GLFW_KEY_L,
        LwjglGlfwKeycode.GLFW_KEY_M.toInt() to ControlEventKeycode.GLFW_KEY_M,
        LwjglGlfwKeycode.GLFW_KEY_N.toInt() to ControlEventKeycode.GLFW_KEY_N,
        LwjglGlfwKeycode.GLFW_KEY_O.toInt() to ControlEventKeycode.GLFW_KEY_O,
        LwjglGlfwKeycode.GLFW_KEY_P.toInt() to ControlEventKeycode.GLFW_KEY_P,
        LwjglGlfwKeycode.GLFW_KEY_Q.toInt() to ControlEventKeycode.GLFW_KEY_Q,
        LwjglGlfwKeycode.GLFW_KEY_R.toInt() to ControlEventKeycode.GLFW_KEY_R,
        LwjglGlfwKeycode.GLFW_KEY_S.toInt() to ControlEventKeycode.GLFW_KEY_S,
        LwjglGlfwKeycode.GLFW_KEY_T.toInt() to ControlEventKeycode.GLFW_KEY_T,
        LwjglGlfwKeycode.GLFW_KEY_U.toInt() to ControlEventKeycode.GLFW_KEY_U,
        LwjglGlfwKeycode.GLFW_KEY_V.toInt() to ControlEventKeycode.GLFW_KEY_V,
        LwjglGlfwKeycode.GLFW_KEY_W.toInt() to ControlEventKeycode.GLFW_KEY_W,
        LwjglGlfwKeycode.GLFW_KEY_X.toInt() to ControlEventKeycode.GLFW_KEY_X,
        LwjglGlfwKeycode.GLFW_KEY_Y.toInt() to ControlEventKeycode.GLFW_KEY_Y,
        LwjglGlfwKeycode.GLFW_KEY_Z.toInt() to ControlEventKeycode.GLFW_KEY_Z,
        LwjglGlfwKeycode.GLFW_KEY_LEFT_BRACKET.toInt() to ControlEventKeycode.GLFW_KEY_LEFT_BRACKET,
        LwjglGlfwKeycode.GLFW_KEY_BACKSLASH.toInt() to ControlEventKeycode.GLFW_KEY_BACKSLASH,
        LwjglGlfwKeycode.GLFW_KEY_RIGHT_BRACKET.toInt() to ControlEventKeycode.GLFW_KEY_RIGHT_BRACKET,
        LwjglGlfwKeycode.GLFW_KEY_GRAVE_ACCENT.toInt() to ControlEventKeycode.GLFW_KEY_GRAVE_ACCENT,
        LwjglGlfwKeycode.GLFW_KEY_WORLD_1.toInt() to ControlEventKeycode.GLFW_KEY_WORLD_1,
        LwjglGlfwKeycode.GLFW_KEY_WORLD_2.toInt() to ControlEventKeycode.GLFW_KEY_WORLD_2,
        LwjglGlfwKeycode.GLFW_KEY_ESCAPE.toInt() to ControlEventKeycode.GLFW_KEY_ESCAPE,
        LwjglGlfwKeycode.GLFW_KEY_ENTER.toInt() to ControlEventKeycode.GLFW_KEY_ENTER,
        LwjglGlfwKeycode.GLFW_KEY_TAB.toInt() to ControlEventKeycode.GLFW_KEY_TAB,
        LwjglGlfwKeycode.GLFW_KEY_BACKSPACE.toInt() to ControlEventKeycode.GLFW_KEY_BACKSPACE,
        LwjglGlfwKeycode.GLFW_KEY_INSERT.toInt() to ControlEventKeycode.GLFW_KEY_INSERT,
        LwjglGlfwKeycode.GLFW_KEY_DELETE.toInt() to ControlEventKeycode.GLFW_KEY_DELETE,
        LwjglGlfwKeycode.GLFW_KEY_RIGHT.toInt() to ControlEventKeycode.GLFW_KEY_RIGHT,
        LwjglGlfwKeycode.GLFW_KEY_LEFT.toInt() to ControlEventKeycode.GLFW_KEY_LEFT,
        LwjglGlfwKeycode.GLFW_KEY_DOWN.toInt() to ControlEventKeycode.GLFW_KEY_DOWN,
        LwjglGlfwKeycode.GLFW_KEY_UP.toInt() to ControlEventKeycode.GLFW_KEY_UP,
        LwjglGlfwKeycode.GLFW_KEY_PAGE_UP.toInt() to ControlEventKeycode.GLFW_KEY_PAGE_UP,
        LwjglGlfwKeycode.GLFW_KEY_PAGE_DOWN.toInt() to ControlEventKeycode.GLFW_KEY_PAGE_DOWN,
        LwjglGlfwKeycode.GLFW_KEY_HOME.toInt() to ControlEventKeycode.GLFW_KEY_HOME,
        LwjglGlfwKeycode.GLFW_KEY_END.toInt() to ControlEventKeycode.GLFW_KEY_END,
        LwjglGlfwKeycode.GLFW_KEY_CAPS_LOCK.toInt() to ControlEventKeycode.GLFW_KEY_CAPS_LOCK,
        LwjglGlfwKeycode.GLFW_KEY_SCROLL_LOCK.toInt() to ControlEventKeycode.GLFW_KEY_SCROLL_LOCK,
        LwjglGlfwKeycode.GLFW_KEY_NUM_LOCK.toInt() to ControlEventKeycode.GLFW_KEY_NUM_LOCK,
        LwjglGlfwKeycode.GLFW_KEY_PRINT_SCREEN.toInt() to ControlEventKeycode.GLFW_KEY_PRINT_SCREEN,
        LwjglGlfwKeycode.GLFW_KEY_PAUSE.toInt() to ControlEventKeycode.GLFW_KEY_PAUSE,
        LwjglGlfwKeycode.GLFW_KEY_F1.toInt() to ControlEventKeycode.GLFW_KEY_F1,
        LwjglGlfwKeycode.GLFW_KEY_F2.toInt() to ControlEventKeycode.GLFW_KEY_F2,
        LwjglGlfwKeycode.GLFW_KEY_F3.toInt() to ControlEventKeycode.GLFW_KEY_F3,
        LwjglGlfwKeycode.GLFW_KEY_F4.toInt() to ControlEventKeycode.GLFW_KEY_F4,
        LwjglGlfwKeycode.GLFW_KEY_F5.toInt() to ControlEventKeycode.GLFW_KEY_F5,
        LwjglGlfwKeycode.GLFW_KEY_F6.toInt() to ControlEventKeycode.GLFW_KEY_F6,
        LwjglGlfwKeycode.GLFW_KEY_F7.toInt() to ControlEventKeycode.GLFW_KEY_F7,
        LwjglGlfwKeycode.GLFW_KEY_F8.toInt() to ControlEventKeycode.GLFW_KEY_F8,
        LwjglGlfwKeycode.GLFW_KEY_F9.toInt() to ControlEventKeycode.GLFW_KEY_F9,
        LwjglGlfwKeycode.GLFW_KEY_F10.toInt() to ControlEventKeycode.GLFW_KEY_F10,
        LwjglGlfwKeycode.GLFW_KEY_F11.toInt() to ControlEventKeycode.GLFW_KEY_F11,
        LwjglGlfwKeycode.GLFW_KEY_F12.toInt() to ControlEventKeycode.GLFW_KEY_F12,
        LwjglGlfwKeycode.GLFW_KEY_KP_0.toInt() to ControlEventKeycode.GLFW_KEY_KP_0,
        LwjglGlfwKeycode.GLFW_KEY_KP_1.toInt() to ControlEventKeycode.GLFW_KEY_KP_1,
        LwjglGlfwKeycode.GLFW_KEY_KP_2.toInt() to ControlEventKeycode.GLFW_KEY_KP_2,
        LwjglGlfwKeycode.GLFW_KEY_KP_3.toInt() to ControlEventKeycode.GLFW_KEY_KP_3,
        LwjglGlfwKeycode.GLFW_KEY_KP_4.toInt() to ControlEventKeycode.GLFW_KEY_KP_4,
        LwjglGlfwKeycode.GLFW_KEY_KP_5.toInt() to ControlEventKeycode.GLFW_KEY_KP_5,
        LwjglGlfwKeycode.GLFW_KEY_KP_6.toInt() to ControlEventKeycode.GLFW_KEY_KP_6,
        LwjglGlfwKeycode.GLFW_KEY_KP_7.toInt() to ControlEventKeycode.GLFW_KEY_KP_7,
        LwjglGlfwKeycode.GLFW_KEY_KP_8.toInt() to ControlEventKeycode.GLFW_KEY_KP_8,
        LwjglGlfwKeycode.GLFW_KEY_KP_9.toInt() to ControlEventKeycode.GLFW_KEY_KP_9,
        LwjglGlfwKeycode.GLFW_KEY_KP_DECIMAL.toInt() to ControlEventKeycode.GLFW_KEY_KP_DECIMAL,
        LwjglGlfwKeycode.GLFW_KEY_KP_DIVIDE.toInt() to ControlEventKeycode.GLFW_KEY_KP_DIVIDE,
        LwjglGlfwKeycode.GLFW_KEY_KP_MULTIPLY.toInt() to ControlEventKeycode.GLFW_KEY_KP_MULTIPLY,
        LwjglGlfwKeycode.GLFW_KEY_KP_SUBTRACT.toInt() to ControlEventKeycode.GLFW_KEY_KP_SUBTRACT,
        LwjglGlfwKeycode.GLFW_KEY_KP_ADD.toInt() to ControlEventKeycode.GLFW_KEY_KP_ADD,
        LwjglGlfwKeycode.GLFW_KEY_KP_ENTER.toInt() to ControlEventKeycode.GLFW_KEY_KP_ENTER,
        LwjglGlfwKeycode.GLFW_KEY_KP_EQUAL.toInt() to ControlEventKeycode.GLFW_KEY_KP_EQUAL,
        LwjglGlfwKeycode.GLFW_KEY_LEFT_SHIFT.toInt() to ControlEventKeycode.GLFW_KEY_LEFT_SHIFT,
        LwjglGlfwKeycode.GLFW_KEY_LEFT_CONTROL.toInt() to ControlEventKeycode.GLFW_KEY_LEFT_CONTROL,
        LwjglGlfwKeycode.GLFW_KEY_LEFT_ALT.toInt() to ControlEventKeycode.GLFW_KEY_LEFT_ALT,
        LwjglGlfwKeycode.GLFW_KEY_LEFT_SUPER.toInt() to ControlEventKeycode.GLFW_KEY_LEFT_SUPER,
        LwjglGlfwKeycode.GLFW_KEY_RIGHT_SHIFT.toInt() to ControlEventKeycode.GLFW_KEY_RIGHT_SHIFT,
        LwjglGlfwKeycode.GLFW_KEY_RIGHT_CONTROL.toInt() to ControlEventKeycode.GLFW_KEY_RIGHT_CONTROL,
        LwjglGlfwKeycode.GLFW_KEY_RIGHT_ALT.toInt() to ControlEventKeycode.GLFW_KEY_RIGHT_ALT,
        LwjglGlfwKeycode.GLFW_KEY_RIGHT_SUPER.toInt() to ControlEventKeycode.GLFW_KEY_RIGHT_SUPER,
        LwjglGlfwKeycode.GLFW_KEY_MENU.toInt() to ControlEventKeycode.GLFW_KEY_MENU,
    )

    fun isPojavLayout(jsonString: String): Boolean {
        return try {
            val obj = lenientJson.decodeFromString<JsonObject>(jsonString)
            !obj.containsKey("editorVersion") && (
                obj.containsKey("mControlDataList") ||
                    obj.containsKey("mDrawerDataList") ||
                    obj.containsKey("mJoystickDataList")
                )
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Attempts to convert a PojavLauncher JSON string into a native ControlLayout.
     * Returns null if the JSON is not a PojavLauncher layout.
     */
    fun tryConvert(jsonString: String, displayName: String? = null): ControlLayout? {
        val root = try {
            lenientJson.decodeFromString<JsonObject>(jsonString)
        } catch (_: Exception) {
            return null
        }

        if (root.containsKey("editorVersion")) return null
        val hasPojavKeys = root.containsKey("mControlDataList") ||
            root.containsKey("mDrawerDataList") ||
            root.containsKey("mJoystickDataList")
        if (!hasPojavKeys) return null

        val version = (root["version"] as? JsonPrimitive)?.intOrNull ?: 8
        val scaledAt = (root["scaledAt"] as? JsonPrimitive)?.floatOrNull ?: 100f
        val sizeScale = (scaledAt / 100f).coerceIn(0.35f, 3.0f)

        val styles = mutableListOf<ButtonStyle>()
        val styleCache = mutableMapOf<String, String>()
        val joystickStyles = mutableListOf<JoystickStyle>()

        fun resolveStyle(
            bgColorInt: Int,
            strokeColorInt: Int,
            strokeWidthRaw: Float,
            cornerRadiusRaw: Float,
            opacityRaw: Float,
            btnMinDimDp: Float
        ): String {
            val alpha = opacityRaw.coerceIn(0f, 1f)
            val borderWidth = strokeWidthRaw.roundToInt().coerceIn(0, 12)
            val radiusDp = ((cornerRadiusRaw.coerceIn(0f, 100f) / 100f) * (btnMinDimDp / 2f)).coerceIn(0f, 100f)
            val key = "$bgColorInt|$strokeColorInt|$borderWidth|${radiusDp.roundToInt()}|${(alpha * 100).roundToInt()}"
            styleCache[key]?.let { return it }

            val uuid = randomUUID()
            val bgColor = if (bgColorInt == 0) Color(0x660B1526) else Color(bgColorInt)
            val pressedBg = bgColor.copy(
                alpha = (bgColor.alpha + 0.25f).coerceAtMost(1f),
                red = (bgColor.red * 0.85f + 0.15f).coerceAtMost(1f),
                green = (bgColor.green * 0.85f + 0.15f).coerceAtMost(1f),
                blue = (bgColor.blue * 0.90f + 0.10f).coerceAtMost(1f),
            )
            val borderColor = if (borderWidth > 0 && strokeColorInt != 0) Color(strokeColorInt) else Color.White.copy(alpha = 0.28f)
            val shape = ButtonShape(radiusDp)
            val config = ButtonStyle.StyleConfig(
                alpha = alpha,
                pressedAlpha = (alpha + 0.18f).coerceAtMost(1f),
                backgroundColor = bgColor,
                pressedBackgroundColor = pressedBg,
                contentColor = Color.White,
                pressedContentColor = Color.White,
                fontSize = null,
                pressedFontSize = null,
                borderWidth = borderWidth,
                pressedBorderWidth = borderWidth,
                borderColor = borderColor,
                pressedBorderColor = Color(0xFF7DD3FC),
                borderRadius = shape,
                pressedBorderRadius = shape
            )
            styles.add(
                ButtonStyle(
                    name = "Pojav ${styles.size + 1}",
                    uuid = uuid,
                    animateSwap = false,
                    commonStyle = true,
                    lightStyle = config,
                    darkStyle = config
                )
            )
            styleCache[key] = uuid
            return uuid
        }

        fun convertButton(
            btnObj: JsonObject,
            overrideEvents: List<ClickEvent>? = null,
            overridePosPx: Pair<Double, Double>? = null
        ): NormalData {
            val name = (btnObj["name"] as? JsonPrimitive)?.contentOrNull.orEmpty()
            val widthDp = (((btnObj["width"] as? JsonPrimitive)?.floatOrNull ?: 50f) * sizeScale).coerceAtLeast(MIN_SIZE_DP)
            val heightDp = (((btnObj["height"] as? JsonPrimitive)?.floatOrNull ?: 50f) * sizeScale).coerceAtLeast(MIN_SIZE_DP)

            val dynX = (btnObj["dynamicX"] as? JsonPrimitive)?.contentOrNull
            val dynY = (btnObj["dynamicY"] as? JsonPrimitive)?.contentOrNull
            val rawX = (btnObj["x"] as? JsonPrimitive)?.floatOrNull?.toDouble() ?: 0.0
            val rawY = (btnObj["y"] as? JsonPrimitive)?.floatOrNull?.toDouble() ?: 0.0

            val posX = overridePosPx?.first ?: evalCoord(dynX, rawX, widthDp.toDouble(), heightDp.toDouble(), isX = true)
            val posY = overridePosPx?.second ?: evalCoord(dynY, rawY, widthDp.toDouble(), heightDp.toDouble(), isX = false)

            val availW = (REF_SCREEN_WIDTH - widthDp).coerceAtLeast(1.0)
            val availH = (REF_SCREEN_HEIGHT - heightDp).coerceAtLeast(1.0)
            val position = ButtonPosition(
                x = ((posX / availW) * 10000.0).roundToInt().coerceIn(0, 10000),
                y = ((posY / availH) * 10000.0).roundToInt().coerceIn(0, 10000)
            )

            val buttonSize = ButtonSize(
                type = ButtonSize.Type.Dp,
                widthDp = widthDp,
                heightDp = heightDp,
                widthPercentage = 1000,
                heightPercentage = 1000,
                widthReference = ButtonSize.Reference.ScreenHeight,
                heightReference = ButtonSize.Reference.ScreenHeight
            )

            val bgColorInt = (btnObj["bgColor"] as? JsonPrimitive)?.intOrNull ?: 0x4D000000
            val strokeColorInt = (btnObj["strokeColor"] as? JsonPrimitive)?.intOrNull ?: -1
            val strokeWidth = (btnObj["strokeWidth"] as? JsonPrimitive)?.floatOrNull ?: 0f
            val cornerRadius = (btnObj["cornerRadius"] as? JsonPrimitive)?.floatOrNull ?: 0f
            val opacity = (btnObj["opacity"] as? JsonPrimitive)?.floatOrNull ?: 1f

            val styleId = resolveStyle(
                bgColorInt = bgColorInt,
                strokeColorInt = strokeColorInt,
                strokeWidthRaw = strokeWidth,
                cornerRadiusRaw = cornerRadius,
                opacityRaw = opacity,
                btnMinDimDp = min(widthDp, heightDp)
            )

            val displayInGame = (btnObj["displayInGame"] as? JsonPrimitive)?.booleanOrNull ?: true
            val displayInMenu = (btnObj["displayInMenu"] as? JsonPrimitive)?.booleanOrNull ?: true
            val visibilityType = when {
                displayInGame && displayInMenu -> VisibilityType.ALWAYS
                displayInGame -> VisibilityType.IN_GAME
                displayInMenu -> VisibilityType.IN_MENU
                else -> VisibilityType.ALWAYS
            }

            val events = overrideEvents ?: parseKeycodes(btnObj["keycodes"] as? JsonArray)

            return NormalData(
                text = createTranslatable(name),
                uuid = getAButtonUUID(),
                position = position,
                buttonSize = buttonSize,
                buttonStyle = styleId,
                visibilityType = visibilityType,
                _clickEvents = events,
                isSwipple = (btnObj["isSwipeable"] as? JsonPrimitive)?.booleanOrNull ?: false,
                isPenetrable = (btnObj["passThruEnabled"] as? JsonPrimitive)?.booleanOrNull ?: false,
                isToggleable = (btnObj["isToggle"] as? JsonPrimitive)?.booleanOrNull ?: false
            )
        }

        val mainButtons = mutableListOf<NormalData>()
        val mainJoysticks = mutableListOf<JoystickData>()
        val extraLayers = mutableListOf<ControlLayer>()

        // 1. Standard buttons
        (root["mControlDataList"] as? JsonArray)?.forEach { elem ->
            val obj = elem as? JsonObject ?: return@forEach
            mainButtons.add(convertButton(obj))
        }

        // 2. Drawer buttons -> toggle button + hidden child layer
        (root["mDrawerDataList"] as? JsonArray)?.forEachIndexed { idx, elem ->
            val drawerObj = elem as? JsonObject ?: return@forEachIndexed
            val propsObj = drawerObj["properties"] as? JsonObject ?: return@forEachIndexed
            val children = drawerObj["buttonProperties"] as? JsonArray ?: JsonArray(emptyList())
            val orientation = (drawerObj["orientation"] as? JsonPrimitive)?.contentOrNull ?: "DOWN"

            val drawerLayerUuid = randomUUID()
            val drawerName = (propsObj["name"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() } ?: "Drawer ${idx + 1}"

            val pW = (((propsObj["width"] as? JsonPrimitive)?.floatOrNull ?: 50f) * sizeScale).coerceAtLeast(MIN_SIZE_DP).toDouble()
            val pH = (((propsObj["height"] as? JsonPrimitive)?.floatOrNull ?: 50f) * sizeScale).coerceAtLeast(MIN_SIZE_DP).toDouble()
            val pX = evalCoord(
                (propsObj["dynamicX"] as? JsonPrimitive)?.contentOrNull,
                (propsObj["x"] as? JsonPrimitive)?.floatOrNull?.toDouble() ?: 0.0,
                pW, pH, isX = true
            )
            val pY = evalCoord(
                (propsObj["dynamicY"] as? JsonPrimitive)?.contentOrNull,
                (propsObj["y"] as? JsonPrimitive)?.floatOrNull?.toDouble() ?: 0.0,
                pW, pH, isX = false
            )

            // Toggle button inside main layer
            mainButtons.add(
                convertButton(
                    btnObj = propsObj,
                    overrideEvents = listOf(ClickEvent(ClickEvent.Type.SwitchLayer, drawerLayerUuid)),
                    overridePosPx = pX to pY
                )
            )

            // Child buttons placed inside a hidden layer
            val childButtons = mutableListOf<NormalData>()
            children.forEachIndexed { childIdx, childElem ->
                val childObj = childElem as? JsonObject ?: return@forEachIndexed
                val cW = (((childObj["width"] as? JsonPrimitive)?.floatOrNull ?: 50f) * sizeScale).coerceAtLeast(MIN_SIZE_DP).toDouble()
                val cH = (((childObj["height"] as? JsonPrimitive)?.floatOrNull ?: 50f) * sizeScale).coerceAtLeast(MIN_SIZE_DP).toDouble()
                val step = childIdx + 1
                val gap = 4.0
                val overridePos: Pair<Double, Double>?
                when (orientation.uppercase()) {
                    "UP" -> {
                        val y = (pY - step * (cH + gap)).coerceAtLeast(0.0)
                        overridePos = Pair(pX, y)
                    }
                    "DOWN" -> {
                        val y = (pY + step * (cH + gap)).coerceAtMost(REF_SCREEN_HEIGHT - cH)
                        overridePos = Pair(pX, y)
                    }
                    "LEFT" -> {
                        val x = (pX - step * (cW + gap)).coerceAtLeast(0.0)
                        overridePos = Pair(x, pY)
                    }
                    "RIGHT" -> {
                        val x = (pX + step * (cW + gap)).coerceAtMost(REF_SCREEN_WIDTH - cW)
                        overridePos = Pair(x, pY)
                    }
                    else -> {
                        overridePos = null // FREE uses child's own dynamicX/dynamicY
                    }
                }
                childButtons.add(convertButton(childObj, overridePosPx = overridePos))
            }

            if (childButtons.isNotEmpty()) {
                extraLayers.add(
                    ControlLayer(
                        name = drawerName,
                        uuid = drawerLayerUuid,
                        hide = true,
                        hideWhenMouse = true,
                        hideWhenGamepad = true,
                        visibilityType = VisibilityType.ALWAYS,
                        normalButtons = childButtons
                    )
                )
            }
        }

        // 3. Joysticks
        (root["mJoystickDataList"] as? JsonArray)?.forEachIndexed { idx, elem ->
            val joyObj = elem as? JsonObject ?: return@forEachIndexed
            val wDp = (((joyObj["width"] as? JsonPrimitive)?.floatOrNull ?: 120f) * sizeScale).coerceAtLeast(20f)
            val hDp = (((joyObj["height"] as? JsonPrimitive)?.floatOrNull ?: 120f) * sizeScale).coerceAtLeast(20f)
            val sizeDp = maxOf(wDp, hDp).coerceAtLeast(20f)

            val posX = evalCoord(
                (joyObj["dynamicX"] as? JsonPrimitive)?.contentOrNull,
                (joyObj["x"] as? JsonPrimitive)?.floatOrNull?.toDouble() ?: 24.0,
                sizeDp.toDouble(), sizeDp.toDouble(), isX = true
            )
            val posY = evalCoord(
                (joyObj["dynamicY"] as? JsonPrimitive)?.contentOrNull,
                (joyObj["y"] as? JsonPrimitive)?.floatOrNull?.toDouble() ?: (REF_SCREEN_HEIGHT - sizeDp - 24.0),
                sizeDp.toDouble(), sizeDp.toDouble(), isX = false
            )
            val availW = (REF_SCREEN_WIDTH - sizeDp).coerceAtLeast(1.0)
            val availH = (REF_SCREEN_HEIGHT - sizeDp).coerceAtLeast(1.0)
            val position = ButtonPosition(
                x = ((posX / availW) * 10000.0).roundToInt().coerceIn(0, 10000),
                y = ((posY / availH) * 10000.0).roundToInt().coerceIn(0, 10000)
            )

            val bgInt = (joyObj["bgColor"] as? JsonPrimitive)?.intOrNull ?: 0x4D000000
            val strokeInt = (joyObj["strokeColor"] as? JsonPrimitive)?.intOrNull ?: -1
            val opacity = ((joyObj["opacity"] as? JsonPrimitive)?.floatOrNull ?: 0.85f).coerceIn(0f, 1f)
            val borderRatio = ((joyObj["strokeWidth"] as? JsonPrimitive)?.intOrNull ?: 2).coerceIn(0, 50)
            val canLock = (joyObj["forwardLock"] as? JsonPrimitive)?.booleanOrNull ?: true

            val joyStyleId = randomUUID()
            val joyConfig = JoystickStyle.StyleConfig(
                alpha = opacity,
                backgroundColor = if (bgInt == 0) Color(0x550B1526) else Color(bgInt),
                joystickColor = Color(0x997DD3FC),
                joystickCanLockColor = Color(0xBB38BDF8),
                joystickLockedColor = Color(0xDD38BDF8),
                lockMarkColor = Color.White,
                borderWidthRatio = borderRatio,
                borderColor = if (strokeInt == 0) Color.White.copy(alpha = 0.4f) else Color(strokeInt),
                backgroundShape = 50,
                joystickShape = 50,
                joystickSize = 0.45f
            )
            joystickStyles.add(
                JoystickStyle(
                    name = "Pojav Joystick ${idx + 1}",
                    uuid = joyStyleId,
                    commonStyle = true,
                    lightStyle = joyConfig,
                    darkStyle = joyConfig
                )
            )

            val displayInGame = (joyObj["displayInGame"] as? JsonPrimitive)?.booleanOrNull ?: true
            val displayInMenu = (joyObj["displayInMenu"] as? JsonPrimitive)?.booleanOrNull ?: true
            val visibilityType = when {
                displayInGame && displayInMenu -> VisibilityType.ALWAYS
                displayInGame -> VisibilityType.IN_GAME
                displayInMenu -> VisibilityType.IN_MENU
                else -> VisibilityType.ALWAYS
            }

            mainJoysticks.add(
                JoystickData(
                    uuid = getAButtonUUID(),
                    position = position,
                    sizeType = ButtonSize.Type.Dp,
                    sizeDp = sizeDp,
                    visibilityType = visibilityType,
                    joystickStyleId = joyStyleId,
                    canLock = canLock,
                    triggerMode = JoystickTriggerMode.DRAG,
                    directionEvents = DefaultDirectionEvents,
                    lockEvents = DefaultLockEvents
                )
            )
        }

        val layers = buildList {
            add(
                ControlLayer(
                    name = "Pojav Main",
                    uuid = randomUUID(),
                    hide = false,
                    hideWhenMouse = true,
                    hideWhenGamepad = true,
                    visibilityType = VisibilityType.ALWAYS,
                    normalButtons = mainButtons,
                    joystickButtons = mainJoysticks
                )
            )
            addAll(extraLayers)
        }

        val cleanName = displayName
            ?.substringAfterLast('/')
            ?.substringAfterLast('\\')
            ?.removeSuffix(".json")
            ?.takeIf { it.isNotBlank() }
            ?: "Pojav Layout"

        return ControlLayout(
            info = ControlLayout.Info(
                name = createTranslatable(cleanName),
                author = createTranslatable("PojavLauncher Import"),
                description = createTranslatable("Auto-converted from PojavLauncher JSON (v$version)"),
                versionCode = version,
                versionName = "Pojav-$version"
            ),
            layers = layers,
            styles = styles,
            joystickStyles = joystickStyles,
            editorVersion = TARGET_EDITOR_VERSION
        )
    }

    private fun parseKeycodes(array: JsonArray?): List<ClickEvent> {
        if (array == null) return emptyList()
        val result = mutableListOf<ClickEvent>()
        array.forEach { elem ->
            val code = (elem as? JsonPrimitive)?.intOrNull ?: return@forEach
            if (code == 0) return@forEach
            when (code) {
                SPECIALBTN_KEYBOARD -> result.add(ClickEvent(ClickEvent.Type.LauncherEvent, LAUNCHER_EVENT_SWITCH_IME))
                SPECIALBTN_MOUSEPRI -> result.add(ClickEvent(ClickEvent.Type.LauncherEvent, ControlEventKeycode.GLFW_MOUSE_BUTTON_LEFT))
                SPECIALBTN_MOUSESEC -> result.add(ClickEvent(ClickEvent.Type.LauncherEvent, ControlEventKeycode.GLFW_MOUSE_BUTTON_RIGHT))
                SPECIALBTN_MOUSEMID -> result.add(ClickEvent(ClickEvent.Type.LauncherEvent, ControlEventKeycode.GLFW_MOUSE_BUTTON_MIDDLE))
                SPECIALBTN_SCROLLUP -> result.add(ClickEvent(ClickEvent.Type.LauncherEvent, LAUNCHER_EVENT_SCROLL_UP))
                SPECIALBTN_SCROLLDOWN -> result.add(ClickEvent(ClickEvent.Type.LauncherEvent, LAUNCHER_EVENT_SCROLL_DOWN))
                SPECIALBTN_MENU -> result.add(ClickEvent(ClickEvent.Type.LauncherEvent, LAUNCHER_EVENT_SWITCH_MENU))
                SPECIALBTN_TOGGLECTRL, SPECIALBTN_VIRTUALMOUSE -> Unit
                else -> {
                    glfwCodeToEvent[code]?.let { eventKey ->
                        result.add(ClickEvent(ClickEvent.Type.Key, eventKey))
                    }
                }
            }
        }
        return result
    }

    private fun evalCoord(
        formula: String?,
        fallback: Double,
        btnWidth: Double,
        btnHeight: Double,
        isX: Boolean
    ): Double {
        if (formula.isNullOrBlank()) return fallback
        val maxVal = if (isX) (REF_SCREEN_WIDTH - btnWidth) else (REF_SCREEN_HEIGHT - btnHeight)
        val substituted = formula
            .replace("\${right}", (REF_SCREEN_WIDTH - btnWidth).toString())
            .replace("\${bottom}", (REF_SCREEN_HEIGHT - btnHeight).toString())
            .replace("\${width}", btnWidth.toString())
            .replace("\${height}", btnHeight.toString())
            .replace("\${screen_width}", REF_SCREEN_WIDTH.toString())
            .replace("\${screen_height}", REF_SCREEN_HEIGHT.toString())
            .replace("\${margin}", REF_MARGIN.toString())
            .replace("\${preferred_scale}", "1.0")
            .replace("\${bar_height}", "0.0")

        return try {
            val value = ExprParser(substituted, REF_DP_PX).parse()
            if (value.isNaN() || value.isInfinite()) fallback else value.coerceIn(0.0, maxVal.coerceAtLeast(0.0))
        } catch (_: Exception) {
            fallback.coerceIn(0.0, maxVal.coerceAtLeast(0.0))
        }
    }

    /**
     * Minimal recursive-descent arithmetic evaluator supporting +, -, *, /, unary +/-, (), dp(), px().
     */
    private class ExprParser(private val src: String, private val dpScale: Double) {
        private var pos = 0

        fun parse(): Double {
            val result = parseExpression()
            return result
        }

        private fun skipSpaces() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                skipSpaces()
                when {
                    eat('+') -> x += parseTerm()
                    eat('-') -> x -= parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                skipSpaces()
                when {
                    eat('*') -> x *= parseFactor()
                    eat('/') -> {
                        val d = parseFactor()
                        x = if (d == 0.0) 0.0 else x / d
                    }
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            skipSpaces()
            if (eat('+')) return parseFactor()
            if (eat('-')) return -parseFactor()
            if (eat('(')) {
                val x = parseExpression()
                eat(')')
                return x
            }
            if (pos < src.length && src[pos].isLetter()) {
                val start = pos
                while (pos < src.length && (src[pos].isLetterOrDigit() || src[pos] == '_')) pos++
                val name = src.substring(start, pos).lowercase()
                skipSpaces()
                if (eat('(')) {
                    val arg = parseExpression()
                    eat(')')
                    return when (name) {
                        "dp" -> arg * dpScale
                        "px" -> arg
                        else -> arg
                    }
                }
                return 0.0
            }
            val start = pos
            while (pos < src.length && (src[pos].isDigit() || src[pos] == '.')) pos++
            return if (pos > start) src.substring(start, pos).toDoubleOrNull() ?: 0.0 else 0.0
        }

        private fun eat(ch: Char): Boolean {
            skipSpaces()
            if (pos < src.length && src[pos] == ch) {
                pos++
                return true
            }
            return false
        }
    }
}
