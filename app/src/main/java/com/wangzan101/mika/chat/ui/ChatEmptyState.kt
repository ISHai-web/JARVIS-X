package com.wangzan101.mika.chat.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.wangzan101.mika.R
import com.wangzan101.mika.ui.theme.MikaIcons
import com.wangzan101.mika.ui.theme.MikaType
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wangzan101.mika.settings.RecommendedTask
import com.wangzan101.mika.ui.theme.MikaMotion
import com.wangzan101.mika.ui.theme.MikaTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalTime
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate

/**
 * 空对话:顶栏和输入框之间上下左右居中,两行问候(按时段的「早上好」和「想让 Mika 做什么？」),下面三条示例。
 * 示例是细线框胶囊、灰色线条小图标,整页没有彩色;推广排前面,点过的以后让给案例库。
 * 键盘弹起时示例收起,输入框上方只剩问候。点示例把提示词填进输入框。
 * 有 [onSkydive] 时示例下面隔开一点,固定一条黑底白字的实心胶囊「在 Mika 里用 ChatGPT 的 Skydive」:
 * 和细线框的示例一眼分开,点了不填输入框,直接进 Skydive 页;第一次点之前带一个小「新」字。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EmptyState(
    conversation: String?,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = false,
    /** 输入框此刻有焦点:失焦的那一刻示例就回来,不等收键盘的动画放完。 */
    fieldFocused: Boolean = false,
    onSkydive: (() -> Unit)? = null,
    onPick: (RecommendedTask) -> Unit,
) {
    val c = MikaTheme.colors
    val context = LocalContext.current
    val hour = remember(conversation) { LocalTime.now().hour }
    // 每次打开一个空对话换一组
    val seed = remember(conversation) { System.nanoTime() }
    val ideas by produceState(emptyList<Idea>(), seed) {
        value = withContext(Dispatchers.IO) { loadEmptyIdeas(context, kotlin.random.Random(seed)) }
    }
    // 键盘动画的目标高度:开始收起时它先变 0(焦点还在),示例跟着这一刻回来,和收键盘的动画一起放
    val keyboardStaying = WindowInsets.imeAnimationTarget.getBottom(LocalDensity.current) > 0
    val typing = fieldFocused && keyboardStaying
    Column(
        modifier.fillMaxSize().padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        JarvisCore(reduceMotion = reduceMotion)
        Spacer(Modifier.height(14.dp))
        Text(
            "J A R V I S   X",
            style = EmptyIdeaText.copy(
                fontSize = 12.sp,
                letterSpacing = 3.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = c.accent,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        Text(ChatCopy.greeting(hour), style = EmptyGreeting, color = c.ink, textAlign = TextAlign.Center)
        Text(ChatCopy.EMPTY_PROMPT, style = EmptyGreeting, color = c.ink, textAlign = TextAlign.Center)
        AnimatedVisibility(
            visible = !typing && ideas.isNotEmpty(),
            enter = if (reduceMotion) EnterTransition.None else fadeIn(tween(240, easing = MikaMotion.Decelerate)) + expandVertically(tween(320, easing = MikaMotion.Decelerate)),
            exit = if (reduceMotion) ExitTransition.None else fadeOut(tween(160)) + shrinkVertically(tween(320, easing = MikaMotion.Decelerate)),
        ) {
            Column(
                Modifier.padding(top = 26.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ideas.forEach { idea ->
                    IdeaChip(idea) {
                        idea.promoId?.let { PromoSeen.mark(context, it) }
                        onPick(idea.task)
                    }
                }
                if (onSkydive != null) {
                    val fresh = remember(conversation) { SKYDIVE_PROMO !in PromoSeen.all(context) }
                    Spacer(Modifier.height(8.dp))
                    SkydiveChip(fresh) {
                        PromoSeen.mark(context, SKYDIVE_PROMO)
                        onSkydive()
                    }
                }
            }
        }
    }
}


/** Animated holographic JARVIS X core. */
@Composable
private fun JarvisCore(reduceMotion: Boolean) {
    val transition = rememberInfiniteTransition(label = "jarvis-core")
    val rotation = if (reduceMotion) 0f else transition.animateFloat(
        0f, 360f,
        infiniteRepeatable(tween(7000, easing = LinearEasing)),
        label = "core-rotation"
    ).value
    val pulse = if (reduceMotion) 0.5f else transition.animateFloat(
        0.25f, 0.85f,
        infiniteRepeatable(tween(1800), repeatMode = RepeatMode.Reverse),
        label = "core-pulse"
    ).value

    Canvas(Modifier.size(190.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.46f

        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0x8834D9FF), Color(0x333A66FF), Color.Transparent),
                center, radius
            ),
            radius = radius,
            center = center
        )

        drawCircle(
            Color(0xFF00D9FF).copy(alpha = 0.30f + pulse * 0.25f),
            radius * 0.96f, center,
            style = Stroke(width = 1.dp.toPx())
        )
        drawCircle(
            Color(0xFF8B5CFF).copy(alpha = 0.75f),
            radius * 0.78f, center,
            style = Stroke(width = 1.5.dp.toPx())
        )
        drawCircle(
            Color(0xFF00D9FF).copy(alpha = 0.45f + pulse * 0.35f),
            radius * 0.61f, center,
            style = Stroke(width = 2.dp.toPx())
        )

        rotate(rotation, pivot = center) {
            drawArc(
                Color(0xFF00E5FF), 10f, 95f, false,
                Offset(center.x - radius, center.y - radius),
                Size(radius * 2f, radius * 2f),
                style = Stroke(width = 4.dp.toPx())
            )
            drawArc(
                Color(0xFF9B75FF), 185f, 80f, false,
                Offset(center.x - radius * 0.84f, center.y - radius * 0.84f),
                Size(radius * 1.68f, radius * 1.68f),
                style = Stroke(width = 3.dp.toPx())
            )
            drawArc(
                Color.White.copy(alpha = 0.8f), 265f, 28f, false,
                Offset(center.x - radius * 0.70f, center.y - radius * 0.70f),
                Size(radius * 1.40f, radius * 1.40f),
                style = Stroke(width = 2.dp.toPx())
            )
        }

        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White, Color(0xFF00D9FF), Color(0xFF164A9A)),
                center, radius * 0.42f
            ),
            radius = radius * (0.32f + pulse * 0.035f),
            center = center
        )
    }
}

/** 一条示例:细线框胶囊,左边灰色线条小图标,一行放不下就省略。 */
@Composable
private fun IdeaChip(idea: Idea, onClick: () -> Unit) {
    val c = MikaTheme.colors
    val shape = RoundedCornerShape(19.dp)

    Row(
        Modifier.widthIn(max = 340.dp)
            .heightIn(min = 42.dp)
            .clip(shape)
            .background(c.glass)
            .border(1.dp, c.glassEdge, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 14.dp, end = 17.dp, top = 9.dp, bottom = 9.dp)
            .testTag("empty-idea"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(idea.icon, null, Modifier.size(17.dp), tint = c.accent)
        Spacer(Modifier.width(10.dp))
        Text(
            idea.task.title,
            style = EmptyIdeaText,
            color = c.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private const val SKYDIVE_PROMO = "skydive-entry"

/** Skydive 入口:黑底白字的实心胶囊,左边手指图标,没点过时末尾一个小「新」字。 */
@Composable
private fun SkydiveChip(fresh: Boolean, onClick: () -> Unit) {
    val c = MikaTheme.colors
    val shape = RoundedCornerShape(20.dp)

    Row(
        Modifier.widthIn(max = 340.dp)
            .heightIn(min = 44.dp)
            .shadow(8.dp, shape)
            .clip(shape)
            .background(c.accent)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 15.dp, end = 17.dp, top = 10.dp, bottom = 10.dp)
            .testTag("empty-skydive"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(MikaIcons.TouchControl, null, Modifier.size(18.dp), tint = c.onAccent)
        Spacer(Modifier.width(9.dp))
        Text(
            stringResource(R.string.skydive_entry),
            style = EmptyIdeaText.copy(fontWeight = FontWeight.SemiBold),
            color = c.onAccent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (fresh) {
            Spacer(Modifier.width(7.dp))
            Text(
                stringResource(R.string.skydive_entry_new),
                style = MikaType.Hint.copy(
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = c.accent,
                modifier = Modifier.clip(RoundedCornerShape(6.dp))
                    .background(c.onAccent)
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            )
        }
    }
}

// ---------- 一问一答 ----------
