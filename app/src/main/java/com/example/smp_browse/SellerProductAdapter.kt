
package com.example.smp_browse

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import java.util.Locale

class SellerProductAdapter(
    private var products: List<Product>
) : RecyclerView.Adapter<SellerProductAdapter.ProductViewHolder>() {

    class ProductViewHolder(view: View) :
        RecyclerView.ViewHolder(view) {
        val image: ImageView =
            view.findViewById(R.id.ivSellerProductImage)
        val title: TextView =
            view.findViewById(R.id.tvSellerProductTitle)
        val category: TextView =
            view.findViewById(R.id.tvSellerProductCategory)
        val price: TextView =
            view.findViewById(R.id.tvSellerProductPrice)
        val stock: TextView =
            view.findViewById(R.id.tvSellerProductStock)
        val status: TextView =
            view.findViewById(R.id.tvSellerProductStatus)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ProductViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_seller_product, parent, false)
        return ProductViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: ProductViewHolder,
        position: Int
    ) {
        val product = products[position]
        holder.title.text = product.title
        holder.category.text = listOf(product.category, product.condition)
            .filter { it.isNotBlank() }
            .joinToString(" / ")
            .ifBlank { "Student listing" }
        holder.price.text = String.format(
            Locale.getDefault(), "R%.2f", product.price
        )
        holder.stock.text = "${product.stockQuantity.coerceAtLeast(0)} in stock"

        val isAvailable = product.stockQuantity > 0
        holder.status.text = if (isAvailable) "Available" else "Out of stock"
        holder.status.setBackgroundResource(
            if (isAvailable) R.drawable.bg_status_delivered else R.drawable.bg_rounded_tag
        )
        holder.status.setTextColor(
            ContextCompat.getColor(
                holder.itemView.context,
                if (isAvailable) R.color.seller_status_available else R.color.seller_status_unavailable
            )
        )

        val imageUrl = product.imageUrls.firstOrNull()
        if (imageUrl.isNullOrBlank()) {
            Glide.with(holder.image).clear(holder.image)
            holder.image.setImageResource(R.drawable.ic_categories)
            holder.image.scaleType = ImageView.ScaleType.CENTER_INSIDE
        } else {
            holder.image.scaleType = ImageView.ScaleType.CENTER_CROP
            Glide.with(holder.image)
                .load(imageUrl)
                .placeholder(R.drawable.ic_categories)
                .error(R.drawable.ic_categories)
                .into(holder.image)
        }
    }

    override fun getItemCount() = products.size

    fun updateProducts(newProducts: List<Product>) {
        products = newProducts
        notifyDataSetChanged()
    }
}
