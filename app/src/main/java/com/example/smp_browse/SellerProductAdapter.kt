
package com.example.smp_browse

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.util.Locale

class SellerProductAdapter(
    private var products: List<Product>
) : RecyclerView.Adapter<SellerProductAdapter.ProductViewHolder>() {
//test
    class ProductViewHolder(view: View) :
        RecyclerView.ViewHolder(view) {
        val title: TextView =
            view.findViewById(R.id.tvSellerProductTitle)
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
        holder.price.text = String.format(
            Locale.getDefault(), "R%.2f", product.price
        )
        holder.stock.text = "Stock: ${product.stockQuantity}"
        holder.status.text =
            if (product.stockQuantity > 0) "Available" else "Out of stock"
    }

    override fun getItemCount() = products.size

    fun updateProducts(newProducts: List<Product>) {
        products = newProducts
        notifyDataSetChanged()
    }
}
