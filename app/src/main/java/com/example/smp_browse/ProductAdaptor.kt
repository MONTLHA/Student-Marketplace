package com.example.smp_browse

import com.bumptech.glide.Glide
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView


class ProductAdapter(
    private var productList: List<Product>,
    private val onItemClick: (Product) -> Unit // This handles clicking an item later
) : RecyclerView.Adapter<ProductAdapter.ProductViewHolder>() {

    // This class holds the references to the views in item_product.xml
    class ProductViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val ivProductImage: ImageView = itemView.findViewById(R.id.ivProductImage)
        val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        val tvSellerInfo: TextView = itemView.findViewById(R.id.tvSellerInfo)
        val tvPrice: TextView = itemView.findViewById(R.id.tvPrice)
        val tvConditionTag: TextView = itemView.findViewById(R.id.tvConditionTag)
        val tvNegotiable: TextView = itemView.findViewById(R.id.tvNegotiable)
    }

    // This creates the view (inflates the XML)
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_product, parent, false)
        return ProductViewHolder(view)
    }
//test
    // This binds the data from the Product object to the views
    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        val currentProduct = productList[position]

        // Set the text
        holder.tvTitle.text = currentProduct.title
        holder.tvPrice.text = "R${currentProduct.price}"
        holder.tvConditionTag.text = currentProduct.condition

        // Assuming you have a way to show the seller's name or department
        holder.tvSellerInfo.text = currentProduct.sellerName

        // Handle Image Loading
        // NOTE: We will use Glide or Coil here later. For now, set a placeholder.
        // Glide.with(holder.itemView.context).load(currentProduct.imageUrls.firstOrNull()).into(holder.ivProductImage)
        // NEW
        val imageUrl = currentProduct.imageUrls.firstOrNull()
            ?: "https://picsum.photos/seed/${currentProduct.id}/400/300"

        Glide.with(holder.itemView.context)
            .load(imageUrl)
            .placeholder(R.drawable.ic_launcher_background) // Shows while loading
            .into(holder.ivProductImage)

        // Handle Negotiable tag visibility (Assuming your Product model has a boolean for this)
        // if (currentProduct.isNegotiable) { holder.tvNegotiable.visibility = View.VISIBLE } else { holder.tvNegotiable.visibility = View.GONE }
        holder.tvNegotiable.visibility = View.VISIBLE // Hardcoded for now

        // Handle clicks
        holder.itemView.setOnClickListener {
            onItemClick(currentProduct)
        }
    }

    // Tell the RecyclerView how many items there are
    override fun getItemCount(): Int {
        return productList.size
    }

    // Helper function to update the list when filters change
    fun updateList(newList: List<Product>) {
        productList = newList
        notifyDataSetChanged() // In a real app, use DiffUtil for better performance
    }
}