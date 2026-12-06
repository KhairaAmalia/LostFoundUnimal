package com.example.lostfoundunimal.ui.main

import android.content.Context
import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.lostfoundunimal.R
import com.example.lostfoundunimal.databinding.ItemGridBinding
import com.example.lostfoundunimal.databinding.ItemRowBinding
import com.example.lostfoundunimal.model.Item
import com.example.lostfoundunimal.model.Status
import com.example.lostfoundunimal.model.Tipe
import com.example.lostfoundunimal.ui.util.ImageUtils
import java.text.SimpleDateFormat
import java.util.Locale

// featured = tampil sebagai kartu grid (dua laporan teratas di Beranda), selain itu sebagai baris daftar.
data class FeedRow(val item: Item, val featured: Boolean = false)

class ItemAdapter(
    private val onClick: (Item) -> Unit
) : ListAdapter<FeedRow, RecyclerView.ViewHolder>(Diff) {

    class GridVH(val binding: ItemGridBinding) : RecyclerView.ViewHolder(binding.root)
    class RowVH(val binding: ItemRowBinding) : RecyclerView.ViewHolder(binding.root)

    fun submitItems(items: List<Item>, featuredCount: Int = 0) {
        submitList(items.mapIndexed { index, item -> FeedRow(item, index < featuredCount) })
    }

    override fun getItemViewType(position: Int): Int =
        if (getItem(position).featured) TYPE_GRID else TYPE_ROW

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_GRID) {
            GridVH(ItemGridBinding.inflate(inflater, parent, false))
        } else {
            RowVH(ItemRowBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val item = getItem(position).item
        when (holder) {
            is GridVH -> bindGrid(holder.binding, item)
            is RowVH -> bindRow(holder.binding, item)
        }
        holder.itemView.setOnClickListener { onClick(item) }
    }

    private fun bindGrid(b: ItemGridBinding, item: Item) {
        val ctx = b.root.context
        b.tvNama.text = item.nama
        b.tvLokasi.text = item.lokasi
        b.tvTanggal.text = tanggal(item)
        b.tvTag.text = tipeLabel(ctx, item)
        ViewCompat.setBackgroundTintList(b.tvTag, ColorStateList.valueOf(tagColor(ctx, item)))
        showPhoto(b.ivFoto, item)
    }

    private fun bindRow(b: ItemRowBinding, item: Item) {
        val ctx = b.root.context
        b.tvOverline.text = overline(ctx, item)
        b.tvNama.text = item.nama
        b.tvLokasi.text = item.lokasi
        b.tvTanggal.text = tanggal(item)
        showPhoto(b.ivFoto, item)
    }

    private fun showPhoto(view: ImageView, item: Item) {
        val bmp = ImageUtils.fromBase64(item.id, item.fotoBase64)
        if (bmp != null) {
            view.scaleType = ImageView.ScaleType.CENTER_CROP
            view.setImageBitmap(bmp)
        } else {
            view.scaleType = ImageView.ScaleType.CENTER
            view.setImageResource(R.drawable.ic_image)
        }
    }

    object Diff : DiffUtil.ItemCallback<FeedRow>() {
        override fun areItemsTheSame(oldItem: FeedRow, newItem: FeedRow) = oldItem.item.id == newItem.item.id
        override fun areContentsTheSame(oldItem: FeedRow, newItem: FeedRow) = oldItem == newItem
    }

    companion object {
        const val TYPE_GRID = 0
        const val TYPE_ROW = 1

        fun tipeLabel(ctx: Context, item: Item): String =
            ctx.getString(if (item.tipe == Tipe.HILANG) R.string.tipe_hilang else R.string.tipe_ditemukan)

        // Hilang = crimson, Ditemukan = navy
        fun tagColor(ctx: Context, item: Item): Int = ContextCompat.getColor(
            ctx, if (item.tipe == Tipe.HILANG) R.color.ketemu_crimson else R.color.ketemu_navy
        )

        // "Ditemukan · Aktif", "Hilang · Diklaim", atau "Sudah dikembalikan"
        fun overline(ctx: Context, item: Item): String {
            if (item.status == Status.SELESAI) return ctx.getString(R.string.status_returned)
            val status = ctx.getString(
                if (item.status == Status.DIKLAIM) R.string.status_diklaim else R.string.status_aktif
            )
            return ctx.getString(R.string.row_overline, tipeLabel(ctx, item), status)
        }
        private val dateFmt by lazy { SimpleDateFormat("d MMM yyyy", Locale.forLanguageTag("id-ID")) }

        fun tanggal(item: Item): String = dateFmt.format(item.tanggal.toDate())
    }
}
