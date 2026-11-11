package com.example.smp_browse

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.android.material.button.MaterialButton
import java.util.Locale

class SellerProductAdapter(
    private var products: List<Product>,
    private val onEditClick: (Product) -> Unit,
    private val onDeleteClick: (Product) -> Unit,
    private val showActions: Boolean = true   // <-- NEW
) : RecyclerView.Adapter<SellerProductAdapter.ProductViewHolder>() {

    class ProductViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val image: ImageView = view.findViewById(R.id.ivSellerProductImage)
        val title: TextView = view.findViewById(R.id.tvSellerProductTitle)
        val price: TextView = view.findViewById(R.id.tvSellerProductPrice)
        val stock: TextView = view.findViewById(R.id.tvSellerProductStock)
        val status: TextView = view.findViewById(R.id.tvSellerProductStatus)
        val btnEdit: MaterialButton = view.findViewById(R.id.btnEditListing)
        val btnDelete: MaterialButton = view.findViewById(R.id.btnDeleteListing)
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
        holder.price.text = String.format(
            Locale.getDefault(), "R%.2f", product.price
        )
        holder.stock.text = "Stock: ${product.stockQuantity.coerceAtLeast(0)}"

        val isAvailable = product.stockQuantity > 0
        holder.status.text = if (isAvailable) "Available" else "Out of stock"
        holder.status.setBackgroundResource(
            if (isAvailable) R.drawable.bg_status_delivered else R.drawable.bg_rounded_tag
        )
        holder.status.setTextColor(
            ContextCompat.getColor(
                holder.itemView.context,
                if (isAvailable) R.color.seller_status_available
                else R.color.seller_status_unavailable
            )
        )

        // Load image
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

        if (showActions) {
            holder.btnEdit.visibility = View.VISIBLE
            holder.btnDelete.visibility = View.VISIBLE
            holder.btnEdit.setOnClickListener { onEditClick(product) }
            holder.btnDelete.setOnClickListener { onDeleteClick(product) }
        } else {
            holder.btnEdit.visibility = View.GONE
            holder.btnDelete.visibility = View.GONE
        }

    }

    override fun getItemCount() = products.size

    fun updateProducts(newProducts: List<Product>) {
        products = newProducts
        notifyDataSetChanged()
    }
}