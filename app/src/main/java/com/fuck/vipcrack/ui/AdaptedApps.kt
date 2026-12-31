package com.fuck.vipcrack.ui

/**
 * 主页「适配软件」的唯一数据来源。版本号与功能说明均对应各适配器实现：
 * - 云挂卡：YunGuaKaHook.java 与 cpp/yunguakacrack.cpp（无版本常量，按 libapp.so 指令签名匹配）
 * - AppShare：AppShareHook.TARGET_VERSION_NAME / TARGET_VERSION_CODE 与各 install* 方法
 * - NewHook：NewHookPatcher.TARGET_VERSION_NAMES 与授权 / 会员卡 Hook
 * - OPPO 健康：HeytapHealthHook.TARGET_VERSION_NAMES 与表盘解锁 / 设备伪装 Hook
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
        version = "libapp.so 指令签名",
        features = listOf(
            "本地积分显示为 999999",
            "激活天数显示为 36500 天",
            "绿色“已激活”状态与徽章文案"
        )
    ),
    AdaptedApp(
        name = "AppShare",
        packageName = "info.muge.appshare",
        version = "6.0.1.beta.1（versionCode 426）",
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
        version = "3.1.8 / 3.1.2",
        features = listOf(
            "授权状态查询返回已授权",
            "会员 / 永久会员校验恒为通过",
            "会员卡文案显示“永久会员”"
        )
    ),
    AdaptedApp(
        name = "OPPO 健康",
        packageName = "com.heytap.health",
        version = "6.14.4（兼容 6.13.2）",
        features = listOf(
            "付费表盘本地解锁（pay = 2）",
            "商店请求头设备型号伪装",
            "H5 设备信息伪装"
        )
    )
)
