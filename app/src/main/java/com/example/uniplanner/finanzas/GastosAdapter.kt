package com.example.uniplanner.finanzas

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.uniplanner.core.model.GastoModel
import com.example.uniplanner.databinding.ItemGastoBinding
import java.util.Locale

class GastosAdapter(
    private var lista: List<GastoModel>,
    private val onDeleteClick: (GastoModel) -> Unit
) : RecyclerView.Adapter<GastosAdapter.GastoViewHolder>() {

    inner class GastoViewHolder(val binding: ItemGastoBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GastoViewHolder {
        val binding = ItemGastoBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return GastoViewHolder(binding)
    }

    override fun onBindViewHolder(holder: GastoViewHolder, position: Int) {
        val item = lista[position]
        holder.binding.tvItemConcepto.text = item.concepto
        holder.binding.tvItemDetalle.text = "${item.categoria} • ${item.fecha}"
        holder.binding.tvItemMonto.text = String.format(Locale.US, "-$%.2f", item.monto)
        holder.binding.btnBorrarGasto.setOnClickListener { onDeleteClick(item) }
    }

    override fun getItemCount(): Int = lista.size

    fun actualizarLista(nuevaLista: List<GastoModel>) {
        lista = nuevaLista
        notifyDataSetChanged()
    }
}