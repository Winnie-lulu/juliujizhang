package com.sauce.bubbleledger.ui.icons

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sauce.bubbleledger.R

/**
 * 手绘图标。全部为 VectorDrawable（矢量），来源：
 *  - 主底本：[Oreo Doodle Icons](https://github.com/oreo-design/doodle-icons)，MIT，作者 Nicole Tang
 *  - 该库缺失的 6 个（衣服/钱包/存钱罐/网络/音乐/调色盘/餐饮/水滴/闪电/图表/靶心/循环）按同一笔触自绘
 *
 * 为什么不用 Canvas 手绘代码：Canvas + Path 画出来的图标在视觉上与专业图标集
 * 差距明显（线条僵硬、比例失调）。改用真实矢量资源后，24dp 下也清晰锐利。
 */
enum class Doodle(@field:DrawableRes val res: Int) {
    Food(R.drawable.ic_food),
    Coffee(R.drawable.ic_coffee),
    Shirt(R.drawable.ic_shirt),
    Home(R.drawable.ic_home),
    Transit(R.drawable.ic_transit),
    Study(R.drawable.ic_study),
    Health(R.drawable.ic_health),
    Fun(R.drawable.ic_fun),
    Sparkle(R.drawable.ic_sparkle),
    Shopping(R.drawable.ic_shopping),
    Wallet(R.drawable.ic_wallet),
    Piggy(R.drawable.ic_piggy),
    Repeat(R.drawable.ic_repeat),
    Phone(R.drawable.ic_phone),
    Wifi(R.drawable.ic_wifi),
    Play(R.drawable.ic_play),
    Cloud(R.drawable.ic_cloud),
    Music(R.drawable.ic_music),
    Game(R.drawable.ic_game),
    Chart(R.drawable.ic_chart),
    Palette(R.drawable.ic_palette),
    Heart(R.drawable.ic_heart),
    Plus(R.drawable.ic_plus),
    Back(R.drawable.ic_back),
    Edit(R.drawable.ic_edit),
    Trash(R.drawable.ic_trash),
    Check(R.drawable.ic_check),
    Calendar(R.drawable.ic_calendar),
    Target(R.drawable.ic_target),
    Bolt(R.drawable.ic_bolt),
    Droplet(R.drawable.ic_droplet),
    Gift(R.drawable.ic_gift),
    More(R.drawable.ic_more),
    ArrowUp(R.drawable.ic_arrow_up),
    ArrowDown(R.drawable.ic_arrow_down),
    Close(R.drawable.ic_close),
    Search(R.drawable.ic_search),
    Gear(R.drawable.ic_gear),
    Receipt(R.drawable.ic_receipt);

    companion object {
        fun of(name: String?): Doodle? =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) }
    }
}

/** 分类默认图标。 */
fun iconForCategory(name: String, stored: String): Doodle {
    Doodle.of(stored)?.let { return it }
    return when (name) {
        "衣" -> Doodle.Shirt
        "食" -> Doodle.Food
        "住" -> Doodle.Home
        "行" -> Doodle.Transit
        "学习" -> Doodle.Study
        "医疗" -> Doodle.Health
        "娱乐" -> Doodle.Fun
        "工资" -> Doodle.Wallet
        "收入探索" -> Doodle.Sparkle
        else -> Doodle.Sparkle
    }
}

fun iconForFixed(stored: String): Doodle = Doodle.of(stored) ?: Doodle.Repeat

/** 可选图标（新建分类时）。 */
val PICKABLE_ICONS = listOf(
    Doodle.Food, Doodle.Coffee, Doodle.Shirt, Doodle.Home,
    Doodle.Transit, Doodle.Study, Doodle.Health, Doodle.Fun,
    Doodle.Shopping, Doodle.Wallet, Doodle.Piggy, Doodle.Gift,
    Doodle.Bolt, Doodle.Droplet, Doodle.Phone, Doodle.Wifi,
    Doodle.Music, Doodle.Cloud, Doodle.Heart, Doodle.Sparkle
)

@Composable
fun DoodleIcon(
    icon: Doodle,
    size: Dp = 22.dp,
    color: Color = Color.Unspecified,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(icon.res),
        contentDescription = null,
        modifier = modifier.size(size),
        colorFilter = if (color == Color.Unspecified) null else ColorFilter.tint(color)
    )
}

@Composable
fun DoodleIcon(
    @DrawableRes res: Int,
    size: Dp = 22.dp,
    color: Color = Color.Unspecified,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(res),
        contentDescription = null,
        modifier = modifier.size(size),
        colorFilter = if (color == Color.Unspecified) null else ColorFilter.tint(color)
    )
}
