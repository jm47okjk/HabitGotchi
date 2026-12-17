package com.jm47.habitgotchi.ui

import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.tabs.TabLayout
import com.jm47.habitgotchi.R
import com.jm47.habitgotchi.data.PreferencesManager
import com.jm47.habitgotchi.model.ShopItem
import com.jm47.habitgotchi.model.ShopItemType
import kotlinx.coroutines.launch

/**
 * Activity for displaying the item shop (Skins and Room Backgrounds).
 * Wires up tab selection, updates item state reactively, and handles buy/equip actions.
 */
class ShopActivity : AppCompatActivity() {

    private lateinit var preferencesManager: PreferencesManager
    private lateinit var shopAdapter: ShopAdapter

    private lateinit var btnShopBack: ImageButton
    private lateinit var tvShopCoins: TextView
    private lateinit var tabLayoutShop: TabLayout
    private lateinit var rvShopItems: RecyclerView

    private var currentTabType: ShopItemType = ShopItemType.SKIN

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_shop)

        preferencesManager = PreferencesManager(this)

        initViews()
        setupRecyclerView()
        setupListeners()
        observePreferences()
    }

    override fun onResume() {
        super.onResume()
        preferencesManager.checkAndResetDailyHabits()
        refreshShopItems()
    }

    private fun initViews() {
        btnShopBack = findViewById(R.id.btnShopBack)
        tvShopCoins = findViewById(R.id.tvShopCoins)
        tabLayoutShop = findViewById(R.id.tabLayoutShop)
        rvShopItems = findViewById(R.id.rvShopItems)
    }

    private fun setupRecyclerView() {
        shopAdapter = ShopAdapter(
            onEquipClicked = { item -> equipItem(item) },
            onBuyClicked = { item -> buyItem(item) },
        )
        rvShopItems.layoutManager = LinearLayoutManager(this)
        rvShopItems.adapter = shopAdapter
    }

    private fun setupListeners() {
        btnShopBack.setOnClickListener {
            finish()
        }

        tabLayoutShop.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                currentTabType = if (tab?.position == 1) {
                    ShopItemType.BACKGROUND
                } else {
                    ShopItemType.SKIN
                }
                refreshShopItems()
            }

            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    private fun observePreferences() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                preferencesManager.updateFlow.collect {
                    refreshShopItems()
                }
            }
        }
    }

    private fun refreshShopItems() {
        val userCoins = preferencesManager.coins
        tvShopCoins.text = String.format(getString(R.string.label_coins_format), userCoins)

        val rawItems = if (currentTabType == ShopItemType.SKIN) {
            ShopItem.getDefaultSkins()
        } else {
            ShopItem.getDefaultBackgrounds()
        }

        val unlockedSkins = preferencesManager.unlockedSkinIds
        val unlockedBgs = preferencesManager.unlockedBackgroundIds
        val activeSkin = preferencesManager.activeSkinId
        val activeBg = preferencesManager.activeBackgroundId

        val updatedItems = rawItems.map { item ->
            val isUnlocked = if (item.type == ShopItemType.SKIN) {
                unlockedSkins.contains(item.id)
            } else {
                unlockedBgs.contains(item.id)
            }

            val isEquipped = if (item.type == ShopItemType.SKIN) {
                activeSkin == item.id
            } else {
                activeBg == item.id
            }

            item.copy(isUnlocked = isUnlocked, isEquipped = isEquipped)
        }

        shopAdapter.updateData(updatedItems, userCoins)
    }

    private fun buyItem(item: ShopItem) {
        val success = preferencesManager.purchaseShopItem(item)
        if (success) {
            if (item.type == ShopItemType.SKIN) {
                preferencesManager.equipSkin(item.id)
            } else {
                preferencesManager.equipBackground(item.id)
            }
            Toast.makeText(this, getString(R.string.toast_shop_bought_equipped, item.name), Toast.LENGTH_SHORT).show()
            refreshShopItems()
        } else {
            Toast.makeText(this, getString(R.string.shop_insufficient_coins), Toast.LENGTH_SHORT).show()
        }
    }

    private fun equipItem(item: ShopItem) {
        val success = if (item.type == ShopItemType.SKIN) {
            preferencesManager.equipSkin(item.id)
        } else {
            preferencesManager.equipBackground(item.id)
        }
        if (success) {
            Toast.makeText(this, getString(R.string.toast_shop_equipped, item.name), Toast.LENGTH_SHORT).show()
            refreshShopItems()
        }
    }
}
