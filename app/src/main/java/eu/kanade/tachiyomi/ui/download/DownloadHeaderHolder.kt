package eu.kanade.tachiyomi.ui.download

import android.annotation.SuppressLint
import android.view.View
import androidx.recyclerview.widget.ItemTouchHelper
import eu.davidea.flexibleadapter.FlexibleAdapter
import eu.davidea.viewholders.ExpandableViewHolder
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.download.DownloadManager
import eu.kanade.tachiyomi.databinding.DownloadHeaderBinding
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

class DownloadHeaderHolder(view: View, adapter: FlexibleAdapter<*>) : ExpandableViewHolder(view, adapter) {

    private val binding = DownloadHeaderBinding.bind(view)

    @SuppressLint("SetTextI18n")
    fun bind(item: DownloadHeaderItem) {
        setDragHandleView(binding.reorder)
        val dm = Injekt.get<DownloadManager>()
        fun paint() {
            val paused = dm.isSourcePaused(item.id)
            binding.title.text = "${item.name} (${item.size})" + if (paused) " ⏸" else ""
            binding.pauseSource.setImageResource(if (paused) R.drawable.ic_play_arrow_24dp else R.drawable.ic_pause_24dp)
        }
        paint()
        binding.pauseSource.setOnClickListener {
            dm.toggleSourcePause(item.id)
            paint()
        }
    }

    override fun onActionStateChanged(position: Int, actionState: Int) {
        super.onActionStateChanged(position, actionState)
        if (actionState == ItemTouchHelper.ACTION_STATE_DRAG) {
            binding.container.isDragged = true
            mAdapter.collapseAll()
        }
    }

    override fun onItemReleased(position: Int) {
        super.onItemReleased(position)
        binding.container.isDragged = false
        val adapter = mAdapter as? DownloadAdapter ?: return
        adapter.expandAll()
        adapter.downloadItemListener.onItemReleased(position)
    }
}
