package com.fuck.vipcrack.ui

import com.fuck.vipcrack.module.AppShareHook
import com.fuck.vipcrack.module.HeytapHealthHook
import com.fuck.vipcrack.module.NewHookPatcher
import com.fuck.vipcrack.module.YunGuaKaHook

/**
 * 主页「适配软件」的唯一数据来源。每个适配软件只保留最新适配版本，
 * 版本号直接取自各适配器的版本常量（单一数据源）：
 * - 云挂卡：YunGuaKaHook.TARGET_VERSION_NAME（对应 libapp.so 偏移校验的构建）
 * - AppShare：AppShareHook.TARGET_VERSION_NAME / TARGET_VERSION_CODE
 * - NewHook：NewHookPatcher.TARGET_VERSION_NAME
 * - OPPO 健康：HeytapHealthHook.TARGET_VERSION_NAME（完整构建名，显示时取前缀版本号）
 */
data class AdaptedApp(
    val name: String,
    val packageName: String,
    val version: String,
    val features: List<String>
)

val AdaptedApps: List<AdaptedApp> = listOf(
    AdaptedApp(
        name = "云挂卡",
        packageName = "com.boktime.steamx",
        version = YunGuaKaHook.TARGET_VERSION_NAME,
        features = listOf(
            "本地积分显示为 999999",
            "激活天数显示为 36500 天",
            "绿色“已激活”状态与徽章文案"
        )
    ),
    AdaptedApp(
        name = "AppShare",
        packageName = "info.muge.appshare",
        version = AppShareHook.TARGET_VERSION_NAME,
        features = listOf(
            "会员 / 试用 / 永久会员标记（MMKV）",
            "会员描述、会员类型与到期时间",
            "用户对象序列化与会员缓存读取",
            "激励视频广告冷却",
            "体检雷达解锁",
            "归档概览会员标记与容量",
            "推送权益（正式会员与频道数）"
        )
    ),
    AdaptedApp(
        name = "NewHook",
        packageName = "com.Lwely.vip",
        version = NewHookPatcher.TARGET_VERSION_NAME,
        features = listOf(
            "授权状态查询返回已授权",
            "会员 / 永久会员校验恒为通过",
            "会员卡文案显示“永久会员”"
        )
    ),
    AdaptedApp(
        name = "OPPO 健康",
        packageName = "com.heytap.health",
        version = HeytapHealthHook.TARGET_VERSION_NAME.substringBefore('_'),
        features = listOf(
            "付费表盘本地解锁（pay = 2）",
            "商店请求头设备型号伪装",
            "H5 设备信息伪装"
        )
    )
)
