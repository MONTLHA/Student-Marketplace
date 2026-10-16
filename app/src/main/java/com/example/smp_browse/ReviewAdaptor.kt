package com.example.smp_browse

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class ReviewAdapter(
    private var reviews: List<Review>
) : RecyclerView.Adapter<ReviewAdapter.ReviewViewHolder>() {

    class ReviewViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvReviewerName: TextView = itemView.findViewById(R.id.tvReviewerName)
        val tvReviewTime: TextView = itemView.findViewById(R.id.tvReviewTime)
        val tvReviewComment: TextView = itemView.findViewById(R.id.tvReviewComment)
        val llReviewStars: LinearLayout = itemView.findViewById(R.id.llReviewStars)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReviewViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_review, parent, false)
        return ReviewViewHolder(view)
    }

    override fun onBindViewHolder(holder: ReviewViewHolder, position: Int) {
        val review = reviews[position]

        holder.tvReviewerName.text = review.buyerName.ifBlank { "Student" }
        holder.tvReviewComment.text = review.comment
        holder.tvReviewTime.text = formatTimeAgo(review.timestamp)

        // Build stars dynamically
        holder.llReviewStars.removeAllViews()
        for (i in 1..5) {
            val star = ImageView(holder.itemView.context).apply {
                val size = (16 * holder.itemView.context.resources.displayMetrics.density).toInt()
                layoutParams = LinearLayout.LayoutParams(size, size).apply {
                    marginEnd = (2 * holder.itemView.context.resources.displayMetrics.density).toInt()
                }
                setImageResource(
                    if (i <= review.rating) R.drawable.ic_star_filled
                    else R.drawable.ic_star_outline
                )
            }
            holder.llReviewStars.addView(star)
        }
    }

    override fun getItemCount(): Int = reviews.size

    /**
     * Converts a millisecond timestamp into a human-readable "2 days ago" string.
     */
    private fun formatTimeAgo(timestamp: Long): String {
        val diff = System.currentTimeMillis() - timestamp
        val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
        val hours = TimeUnit.MILLISECONDS.toHours(diff)
        val days = TimeUnit.MILLISECONDS.toDays(diff)

        return when {
            minutes < 1 -> "Just now"
            minutes < 60 -> "$minutes min ago"
            hours < 24 -> "$hours hr ago"
            days < 7 -> "$days day${if (days > 1) "s" else ""} ago"
            else -> SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(timestamp))
        }
    }
}