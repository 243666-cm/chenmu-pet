package com.chenmu.pet

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * 小海豹绘制View —— 移植自HTML版SVG绘制逻辑
 * 支持4种情绪：blink(眨眼), normal(正常), shy(害羞), happy(开心)
 * 支持触摸拖拽
 */
class SealPetView(context: Context) : View(context) {

    // ============ 情绪状态 ============
    enum class Emotion { BLINK, NORMAL, SHY, HAPPY }
    var currentEmotion: Emotion = Emotion.BLINK
        set(value) {
            field = value
            invalidate()
        }

    // ============ 自动眨眼计时 ============
    private var isEyeClosed = false
    private var blinkAnimProgress = 0f // 0~1

    // ============ 浮动动画 ============
    private var floatOffset = 0f
    private var floatAngle = 0f

    // ============ 触摸拖拽 ============
    var onDragListener: ((Float, Float) -> Unit)? = null
    var onDoubleTapListener: (() -> Unit)? = null

    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var isDragging = false
    private var lastTapTime = 0L

    // ============ 画笔们 ============
    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
        setShadowLayer(6f, 0f, 4f, Color.argb(40, 0, 0, 0))
    }
    private val bodyStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(208, 208, 208)
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
    }
    private val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(51, 51, 51)
        style = Paint.Style.FILL
    }
    private val eyeStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(51, 51, 51)
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
        strokeCap = Paint.Cap.ROUND
    }
    private val nosePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(51, 51, 51)
        style = Paint.Style.FILL
    }
    private val cheekPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(255, 181, 197)
        style = Paint.Style.FILL
    }
    private val cheekLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(255, 122, 148)
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
        strokeCap = Paint.Cap.ROUND
    }
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    // 气泡装饰画笔（害羞版）
    private val bubblePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(255, 179, 198)
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
    }
    private val bubblePopPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(255, 141, 161)
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
    }

    init {
        // 启动浮动动画
        postDelayed(object : Runnable {
            override fun run() {
                floatAngle += 0.03f
                floatOffset = sin(floatAngle) * 3f
                invalidate()
                postDelayed(this, 50)
            }
        }, 50)

        // 自动眨眼
        scheduleBlink()
    }

    private fun scheduleBlink() {
        postDelayed({
            if (currentEmotion == Emotion.BLINK && !isEyeClosed) {
                isEyeClosed = true
                blinkAnimProgress = 0f
                // 闭眼持续200ms
                postDelayed({
                    isEyeClosed = false
                    invalidate()
                }, 200)
                invalidate()
            }
            scheduleBlink()
        }, (3500 + Random.nextLong(3000)))
    }

    // ============ 测量 ============
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = (w * 280f / 220f).toInt()
        setMeasuredDimension(w, h)
    }

    // ============ 绘制 ============
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val scale = w / 220f

        canvas.save()
        canvas.scale(scale, scale)
        canvas.translate(0f, floatOffset)

        // 背景圆角矩形
        val bgColor = if (currentEmotion == Emotion.SHY) Color.rgb(255, 228, 236) else Color.rgb(232, 244, 248)
        bgPaint.color = bgColor
        canvas.drawRoundRect(0f, 0f, 220f, 280f, 20f, 20f, bgPaint)

        // === 害羞版：气泡装饰 ===
        if (currentEmotion == Emotion.SHY) {
            drawBubbles(canvas)
        }

        // === W形尾巴 ===
        canvas.save()
        canvas.rotate(-15f, 155f, 196f)
        canvas.drawRoundRect(148f, 174f, 162f, 196f, 4f, 4f, bodyPaint)
        canvas.drawRoundRect(148f, 174f, 162f, 196f, 4f, 4f, bodyStrokePaint)
        canvas.restore()

        canvas.save()
        canvas.rotate(15f, 168f, 196f)
        canvas.drawRoundRect(161f, 174f, 175f, 196f, 4f, 4f, bodyPaint)
        canvas.drawRoundRect(161f, 174f, 175f, 196f, 4f, 4f, bodyStrokePaint)
        canvas.restore()

        // === 身体（主躯干） ===
        canvas.drawRoundRect(38f, 64f, 182f, 200f, 55f, 55f, bodyPaint)
        canvas.drawRoundRect(38f, 64f, 182f, 200f, 55f, 55f, bodyStrokePaint)

        // === 头顶小毛 ===
        canvas.save()
        canvas.rotate(-10f, 104f, 54f)
        canvas.drawRoundRect(100f, 49f, 108f, 59f, 3f, 3f, bodyPaint)
        canvas.drawRoundRect(100f, 49f, 108f, 59f, 3f, 3f, bodyStrokePaint)
        canvas.restore()

        canvas.save()
        canvas.rotate(10f, 116f, 53f)
        canvas.drawRoundRect(112f, 47f, 120f, 59f, 3f, 3f, bodyPaint)
        canvas.drawRoundRect(112f, 47f, 120f, 59f, 3f, 3f, bodyStrokePaint)
        canvas.restore()

        // === 根据情绪画眼睛、腮红 ===
        when (currentEmotion) {
            Emotion.BLINK -> drawBlinkEyes(canvas)
            Emotion.NORMAL -> drawNormalEyes(canvas)
            Emotion.SHY -> drawShyEyes(canvas)
            Emotion.HAPPY -> drawHappyEyes(canvas)
        }

        // === 鼻子（所有情绪通用） ===
        canvas.drawCircle(106f, 145f, 5f, nosePaint)
        canvas.drawCircle(113f, 145f, 5f, nosePaint)

        // === 侧鳍 ===
        drawFin(canvas, 30f, 138f)
        drawFin(canvas, 190f, 138f)

        canvas.restore()
    }

    // ============ 各种表情的眼睛绘制 ============

    private fun drawBlinkEyes(canvas: Canvas) {
        // 左眉
        val path = Path()
        path.moveTo(84f, 128f)
        path.quadTo(89f, 124f, 95f, 127f)
        canvas.drawPath(path, eyeStrokePaint)

        if (isEyeClosed) {
            // 闭眼——画一条横线
            canvas.drawLine(89f, 135f, 101f, 135f, eyeStrokePaint)
            canvas.drawLine(130f, 135f, 124f, 135f, eyeStrokePaint)
        } else {
            // 左眼方形
            canvas.drawRoundRect(89f, 130f, 101f, 140f, 2f, 2f, eyePaint)
            // 右眼wink（三角形）
            val winkPath = Path()
            winkPath.moveTo(130f, 139f)
            winkPath.lineTo(124f, 135f)
            winkPath.lineTo(130f, 131f)
            winkPath.close()
            canvas.drawPath(winkPath, eyePaint)
        }

        // 腮红
        canvas.drawRoundRect(76f, 140f, 94f, 154f, 6f, 6f, cheekPaint.apply { alpha = 102 })
        canvas.drawRoundRect(126f, 140f, 144f, 154f, 6f, 6f, cheekPaint.apply { alpha = 102 })
    }

    private fun drawNormalEyes(canvas: Canvas) {
        // 标准方形双眼
        canvas.drawRoundRect(89f, 130f, 101f, 140f, 2f, 2f, eyePaint)
        canvas.drawRoundRect(119f, 130f, 131f, 140f, 2f, 2f, eyePaint)

        // 腮红
        canvas.drawRoundRect(76f, 140f, 94f, 154f, 6f, 6f, cheekPaint.apply { alpha = 102 })
        canvas.drawRoundRect(126f, 140f, 144f, 154f, 6f, 6f, cheekPaint.apply { alpha = 102 })
    }

    private fun drawShyEyes(canvas: Canvas) {
        // 大圆眼
        canvas.drawCircle(95f, 134f, 4f, eyePaint)
        canvas.drawCircle(125f, 134f, 4f, eyePaint)

        // 腮红 + 竖线
        canvas.drawRoundRect(76f, 140f, 94f, 154f, 6f, 6f, cheekPaint.apply { alpha = 153 })
        cheekPaint.alpha = 153
        for (x in floatArrayOf(80f, 85f, 90f)) {
            canvas.drawLine(x, 142f, x, 152f, cheekLinePaint)
        }
        canvas.drawRoundRect(126f, 140f, 144f, 154f, 6f, 6f, cheekPaint)
        for (x in floatArrayOf(130f, 135f, 140f)) {
            canvas.drawLine(x, 142f, x, 152f, cheekLinePaint)
        }
    }

    private fun drawHappyEyes(canvas: Canvas) {
        // 月牙弯弯眼
        val path1 = Path()
        path1.moveTo(89f, 134f)
        path1.quadTo(95f, 128f, 101f, 134f)
        canvas.drawPath(path1, eyeStrokePaint)

        val path2 = Path()
        path2.moveTo(119f, 134f)
        path2.quadTo(125f, 128f, 131f, 134f)
        canvas.drawPath(path2, eyeStrokePaint)

        // 腮红
        canvas.drawRoundRect(76f, 140f, 94f, 154f, 6f, 6f, cheekPaint.apply { alpha = 127 })
        canvas.drawRoundRect(126f, 140f, 144f, 154f, 6f, 6f, cheekPaint.apply { alpha = 127 })
    }

    // ============ 工具方法 ============

    private fun drawFin(canvas: Canvas, cx: Float, cy: Float) {
        canvas.save()
        canvas.translate(cx, cy)
        canvas.drawRoundRect(-12f, -10f, 12f, 10f, 8f, 8f, bodyPaint)
        canvas.drawRoundRect(-12f, -10f, 12f, 10f, 8f, 8f, bodyStrokePaint)
        canvas.restore()
    }

    private fun drawBubbles(canvas: Canvas) {
        val bubbles = arrayOf(
            floatArrayOf(45f, 36f, 6f), floatArrayOf(168f, 30f, 5f),
            floatArrayOf(30f, 80f, 4f), floatArrayOf(190f, 70f, 6f),
            floatArrayOf(22f, 130f, 5f), floatArrayOf(198f, 120f, 4f),
            floatArrayOf(40f, 170f, 3f), floatArrayOf(180f, 165f, 5f),
            floatArrayOf(55f, 215f, 4f), floatArrayOf(165f, 210f, 3f)
        )
        for ((bx, by, br) in bubbles) {
            canvas.drawCircle(bx, by, br, bubblePaint)
        }

        // 气泡pop线条
        val pops = arrayOf(
            floatArrayOf(28f, 52f), floatArrayOf(22f, 46f),
            floatArrayOf(28f, 52f), floatArrayOf(24f, 58f),
            floatArrayOf(28f, 52f), floatArrayOf(34f, 48f),
            floatArrayOf(28f, 52f), floatArrayOf(32f, 56f)
        )
        for (i in pops.indices step 2) {
            if (i + 1 < pops.size) {
                canvas.drawLine(pops[i][0], pops[i][1], pops[i + 1][0], pops[i + 1][1], bubblePopPaint)
            }
        }
    }

    // ============ 触摸事件（拖拽） ============
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                lastTouchX = event.rawX
                lastTouchY = event.rawY
                isDragging = false

                // 双击检测
                val now = System.currentTimeMillis()
                if (now - lastTapTime < 300) {
                    onDoubleTapListener?.invoke()
                    lastTapTime = 0
                    return true
                }
                lastTapTime = now
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - lastTouchX
                val dy = event.rawY - lastTouchY
                if (sqrt(dx * dx + dy * dy) > 10f) {
                    isDragging = true
                    onDragListener?.invoke(event.rawX, event.rawY)
                }
                lastTouchX = event.rawX
                lastTouchY = event.rawY
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (!isDragging) {
                    // 单击切换情绪
                    currentEmotion = Emotion.values()[(currentEmotion.ordinal + 1) % Emotion.values().size]
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
