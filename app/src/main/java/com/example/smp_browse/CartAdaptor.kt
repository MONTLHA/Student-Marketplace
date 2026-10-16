package com.example.smp_browse

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide

class CartAdapter(
    private var cartItems: List<CartItem>,
    private val onDeleteClick: (CartItem) -> Unit,
    private val onIncreaseClick: (CartItem) -> Unit,
    private val onDecreaseClick: (CartItem) -> Unit
) : RecyclerView.Adapter<CartAdapter.CartViewHolder>() {

    class CartViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val ivCartImage: ImageView = itemView.findViewById(R.id.ivCartImage)
        val tvCartTitle: TextView = itemView.findViewById(R.id.tvCartTitle)
        val tvCartSeller: TextView = itemView.findViewById(R.id.tvCartSeller)
        val tvCartPrice: TextView = itemView.findViewById(R.id.tvCartPrice)
        val ivDelete: ImageView = itemView.findViewById(R.id.ivDelete)
        val tvQuantity: TextView = itemView.findViewById(R.id.tvQuantity)
        val btnIncrease: TextView = itemView.findViewById(R.id.btnIncrease)
        val btnDecrease: TextView = itemView.findViewById(R.id.btnDecrease)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CartViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_cart_product, parent, false)
        return CartViewHolder(view)
    }

    override fun onBindViewHolder(holder: CartViewHolder, position: Int) {
        val cartItem = cartItems[position]
        val product = cartItem.product

        holder.tvCartTitle.text = product.title
        holder.tvCartSeller.text = product.sellerName
        holder.tvCartPrice.text = "R%.2f".format(cartItem.lineTotal)
        holder.tvQuantity.text = cartItem.quantity.toString()

        val imageUrl = product.imageUrls.firstOrNull()
            ?: "https://picsum.photos/seed/${product.id}/200/200"

        Glide.with(holder.itemView.context)
            .load(imageUrl)
            .placeholder(R.drawable.ic_launcher_background)
            .into(holder.ivCartImage)

        holder.ivDelete.setOnClickListener { onDeleteClick(cartItem) }
        holder.btnIncrease.setOnClickListener { onIncreaseClick(cartItem) }
        holder.btnDecrease.setOnClickListener { onDecreaseClick(cartItem) }
    }

    override fun getItemCount(): Int = cartItems.size
}