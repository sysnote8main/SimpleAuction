package com.sysnote8.simpleauction.application.port

/**
 * アイテムシリアライザポート
 *
 * ItemStackと文字列の変換を抽象化するインターフェース。
 * インフラストラクチャ層で実装される。
 */
interface ItemSerializerPort {
    fun serialize(item: Any): String

    fun deserialize(data: String): Any
}
