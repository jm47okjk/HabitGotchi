package com.jm47.habitgotchi.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.jm47.habitgotchi.R
import com.jm47.habitgotchi.model.ShopItem
import com.jm47.habitgotchi.model.ShopItemType

/**
 * RecyclerView.Adapter for displaying customizable shop items (Skins and Room Backgrounds).
 */
class ShopAdapter(
    private var items: List<ShopItem> = emptyList(),
    private var userCoins: Int = 0,
    private val onEquipClicked: (ShopItem) -> Unit,
    private val onBuyClicked: (ShopItem) -> Unit,
) : RecyclerView.Adapter<ShopAdapter.ShopViewHolder>() {

    fun updateData(newItems: List<ShopItem>, coins: Int) {
        this.items = newItems
        this.userCoins = coins
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ShopViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_shop, parent, false)
        return ShopViewHolder(view)
    }

    override fun onBindViewHolder(holder: ShopViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class ShopViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val imgItemPreview: ImageView = itemView.findViewById(R.id.imgItemPreview)
        private val tvItemName: TextView = itemView.findViewById(R.id.tvItemName)
        private val tvItemType: TextView = itemView.findViewById(R.id.tvItemType)
        private val layoutItemPrice: View = itemView.findViewById(R.id.layoutItemPrice)
        private val tvItemPrice: TextView = itemView.findViewById(R.id.tvItemPrice)
        private val btnItemAction: MaterialButton = itemView.findViewById(R.id.btnItemAction)

        fun bind(item: ShopItem) {
            val context = itemView.context
            imgItemPreview.setImageResource(item.drawableRes)
            tvItemName.text = item.name
            tvItemType.text = if (item.type == ShopItemType.SKIN) {
                context.getString(R.string.shop_item_type_skin)
            } else {
                context.getString(R.string.shop_item_type_bg)
            }

            when {
                item.isEquipped -> {
                    btnItemAction.isEnabled = false
                    btnItemAction.text = context.getString(R.string.shop_equipped)
                    btnItemAction.backgroundTintList =
                        ContextCompat.getColorStateList(context, R.color.disabled_btn)
                    btnItemAction.setTextColor(
                        ContextCompat.getColor(context, R.color.text_secondary)
                    )
                    layoutItemPrice.visibility = View.GONE
                    btnItemAction.setOnClickListener(null)
                }
                item.isUnlocked -> {
                    btnItemAction.isEnabled = true
                    btnItemAction.text = context.getString(R.string.shop_equip)
                    btnItemAction.backgroundTintList =
                        ContextCompat.getColorStateList(context, R.color.secondary)
                    btnItemAction.setTextColor(
                        ContextCompat.getColor(context, R.color.black)
                    )
                    layoutItemPrice.visibility = View.GONE
                    btnItemAction.setOnClickListener {
                        onEquipClicked(item)
                    }
                }
                else -> {
                    val canAfford = userCoins >= item.price
                    btnItemAction.isEnabled = true
                    btnItemAction.text = context.getString(R.string.shop_buy)
                    btnItemAction.backgroundTintList =
                        ContextCompat.getColorStateList(context, R.color.primary)
                    btnItemAction.setTextColor(
                        ContextCompat.getColor(context, R.color.black)
                    )
                    layoutItemPrice.visibility = View.VISIBLE
                    tvItemPrice.text = String.format(
                        context.getString(R.string.shop_item_price_format),
                        item.price,
                    )
                    tvItemPrice.setTextColor(
                        ContextCompat.getColor(
                            context,
                            if (canAfford) R.color.gold_coins else R.color.pet_needy_red
                        )
                    )
                    btnItemAction.setOnClickListener {
                        if (canAfford) {
                            onBuyClicked(item)
                        } else {
                            Toast.makeText(
                                context,
                                context.getString(R.string.shop_insufficient_coins),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }
        }
    }
}
