package com.jm47.habitgotchi.model

import androidx.annotation.DrawableRes
import com.jm47.habitgotchi.R

/**
 * Type category for items available in the shop.
 */
enum class ShopItemType {
    SKIN,
    BACKGROUND
}

/**
 * Data class representing a customizable shop item (skin or background).
 */
data class ShopItem(
    val id: String,
    val name: String,
    val price: Int,
    val type: ShopItemType,
    @field:DrawableRes val drawableRes: Int,
    val isUnlocked: Boolean = false,
    val isEquipped: Boolean = false
) {
    companion object {
        fun getDefaultSkins(): List<ShopItem> = listOf(
            ShopItem(
                id = "skin_default",
                name = "Gato Clássico",
                price = 0,
                type = ShopItemType.SKIN,
                drawableRes = R.drawable.ic_pet_default_happy,
                isUnlocked = true,
                isEquipped = true
            ),
            ShopItem(
                id = "skin_ninja",
                name = "Bichinho Ninja",
                price = 150,
                type = ShopItemType.SKIN,
                drawableRes = R.drawable.ic_pet_ninja_happy,
                isUnlocked = false,
                isEquipped = false
            ),
            ShopItem(
                id = "skin_wizard",
                name = "Mago Mágico",
                price = 250,
                type = ShopItemType.SKIN,
                drawableRes = R.drawable.ic_pet_wizard_happy,
                isUnlocked = false,
                isEquipped = false
            ),
            ShopItem(
                id = "skin_robot",
                name = "Robô Futurista",
                price = 350,
                type = ShopItemType.SKIN,
                drawableRes = R.drawable.ic_pet_robot_happy,
                isUnlocked = false,
                isEquipped = false
            )
        )

        fun getDefaultBackgrounds(): List<ShopItem> = listOf(
            ShopItem(
                id = "bg_default",
                name = "Quarto Padrão",
                price = 0,
                type = ShopItemType.BACKGROUND,
                drawableRes = R.drawable.bg_room_default,
                isUnlocked = true,
                isEquipped = true
            ),
            ShopItem(
                id = "bg_cozy",
                name = "Quarto Aconchegante",
                price = 100,
                type = ShopItemType.BACKGROUND,
                drawableRes = R.drawable.bg_room_cozy,
                isUnlocked = false,
                isEquipped = false
            ),
            ShopItem(
                id = "bg_starry",
                name = "Estação Espacial",
                price = 200,
                type = ShopItemType.BACKGROUND,
                drawableRes = R.drawable.bg_room_starry,
                isUnlocked = false,
                isEquipped = false
            ),
            ShopItem(
                id = "bg_nature",
                name = "Quarto Natureza",
                price = 300,
                type = ShopItemType.BACKGROUND,
                drawableRes = R.drawable.bg_room_nature,
                isUnlocked = false,
                isEquipped = false
            )
        )
    }
}
