package com.example.lostfoundunimal.ui.main

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import androidx.annotation.AttrRes
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.lostfoundunimal.R
import com.example.lostfoundunimal.databinding.ItemCardBinding
import com.example.lostfoundunimal.model.Item
import com.example.lostfoundunimal.model.Status
import com.example.lostfoundunimal.model.Tipe
import com.example.lostfoundunimal.ui.util.DateFormats
import com.example.lostfoundunimal.ui.util.ImageUtils
import com.google.android.material.chip.Chip
import com.google.android.material.color.MaterialColors

class ItemAdapter(
    private val onClick: (Item) -> Unit
) : ListAdapter<Item, ItemAdapter.VH>(Diff) {

    class VH(val binding: ItemCardBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemCardBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        val b = holder.binding
        val ctx = b.root.context

        b.tvNama.text = item.nama
        b.tvLokasi.text = item.lokasi
        b.tvTanggal.text = DateFormats.format(item.tanggal)

        val isLost = item.tipe == Tipe.HILANG
        b.chipTipe.text = ctx.getString(if (isLost) R.string.tipe_hilang else R.string.tipe_ditemukan)
        b.chipTipe.tint(
            if (isLost) com.google.android.material.R.attr.colorErrorContainer
            else com.google.android.material.R.attr.colorPrimaryContainer,
            if (isLost) com.google.android.material.R.attr.colorOnErrorContainer
            else com.google.android.material.R.attr.colorOnPrimaryContainer
        )

        b.chipStatus.text = ctx.getString(
            when (item.status) {
                Status.DIKLAIM -> R.string.status_diklaim
                Status.SELESAI -> R.string.status_selesai
                else -> R.string.status_aktif
            }
        )
        b.chipStatus.tint(
            com.google.android.material.R.attr.colorSecondaryContainer,
            com.google.android.material.R.attr.colorOnSecondaryContainer
        )

        val bmp = ImageUtils.fromBase64(item.id, item.fotoBase64)
        if (bmp != null) {
            b.ivFoto.scaleType = ImageView.ScaleType.CENTER_CROP
            b.ivFoto.setImageBitmap(bmp)
        } else {
            b.ivFoto.scaleType = ImageView.ScaleType.CENTER
            b.ivFoto.setImageResource(R.drawable.ic_image)
        }

        b.root.setOnClickListener { onClick(item) }
    }

    private fun Chip.tint(@AttrRes bg: Int, @AttrRes fg: Int) {
        chipBackgroundColor = ColorStateList.valueOf(MaterialColors.getColor(this, bg))
        setTextColor(MaterialColors.getColor(this, fg))
    }

    object Diff : DiffUtil.ItemCallback<Item>() {
        override fun areItemsTheSame(oldItem: Item, newItem: Item) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Item, newItem: Item) = oldItem == newItem
    }
}
