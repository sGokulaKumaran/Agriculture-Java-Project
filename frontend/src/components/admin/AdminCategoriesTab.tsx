import { Edit3, FolderPlus, Loader2, Save, Trash2, X } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { adminApi, extractErrorMessage } from '../../api'
import { useToast } from '../../context/useToast'
import type { Category } from '../../types'

interface AdminCategoriesTabProps {
  categories: Category[]
  onCategoriesChange: (updater: (prev: Category[]) => Category[]) => void
  onCategoryUpdated?: () => Promise<void>
}

export function AdminCategoriesTab({
  categories,
  onCategoriesChange,
  onCategoryUpdated,
}: AdminCategoriesTabProps) {
  const { showToast } = useToast()
  const [name, setName] = useState('')
  const [description, setDescription] = useState('')
  const [editingId, setEditingId] = useState<number | null>(null)
  const [submitting, setSubmitting] = useState(false)
  const [busyId, setBusyId] = useState<number | null>(null)

  const resetForm = () => {
    setEditingId(null)
    setName('')
    setDescription('')
  }

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    if (name.trim().length < 2) {
      showToast('Category name must be at least 2 characters.', 'error')
      return
    }

    setSubmitting(true)
    try {
      const payload = { name: name.trim(), description: description.trim() || undefined }
      if (editingId !== null) {
        const updated = await adminApi.updateCategory(editingId, payload)
        onCategoriesChange((prev) => prev.map((c) => (c.id === updated.id ? updated : c)))
        showToast(`Updated category "${updated.name}"`, 'success')
        if (onCategoryUpdated) {
          try {
            await onCategoryUpdated()
          } catch {
            // Non-fatal: category update succeeded even if background product refresh failed
          }
        }
      } else {
        const created = await adminApi.createCategory(payload)
        onCategoriesChange((prev) => [...prev, created])
        showToast(`Created category "${created.name}"`, 'success')
      }
      resetForm()
    } catch (err) {
      showToast(extractErrorMessage(err, 'Failed to save category'), 'error')
    } finally {
      setSubmitting(false)
    }
  }

  const handleDelete = async (category: Category) => {
    if (!window.confirm(`Delete category "${category.name}"?`)) {
      return
    }
    setBusyId(category.id)
    try {
      await adminApi.deleteCategory(category.id)
      onCategoriesChange((prev) => prev.filter((c) => c.id !== category.id))
      if (editingId === category.id) resetForm()
      showToast(`Deleted category "${category.name}"`, 'info')
    } catch (err) {
      showToast(extractErrorMessage(err, 'Cannot delete category'), 'error')
    } finally {
      setBusyId(null)
    }
  }

  return (
    <div className="mt-6 grid gap-6 lg:grid-cols-3">
      <form onSubmit={handleSubmit} className="h-fit rounded-2xl border border-stone-200 bg-white p-5 shadow-xs">
        <div className="flex items-center justify-between">
          <h2 className="text-base font-bold text-stone-900">
            {editingId !== null ? 'Edit Category' : 'Add Category'}
          </h2>
          {editingId !== null && (
            <button type="button" onClick={resetForm} className="text-xs font-medium text-stone-500 hover:text-stone-800">
              <X className="inline h-3.5 w-3.5" /> Cancel
            </button>
          )}
        </div>

        <div className="mt-4 space-y-3">
          <div>
            <label htmlFor="cat-name" className="mb-1 block text-xs font-medium text-stone-700">
              Category Name *
            </label>
            <input
              id="cat-name"
              type="text"
              required
              minLength={2}
              maxLength={80}
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="e.g. Organic Honey"
              className="vh-input"
            />
          </div>

          <div>
            <label htmlFor="cat-desc" className="mb-1 block text-xs font-medium text-stone-700">
              Description
            </label>
            <textarea
              id="cat-desc"
              rows={2}
              maxLength={255}
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Short description for marketplace shoppers"
              className="vh-input"
            />
          </div>

          <button type="submit" disabled={submitting} className="vh-btn-primary w-full">
            {submitting ? (
              <Loader2 className="h-4 w-4 animate-spin" />
            ) : editingId !== null ? (
              <Save className="h-4 w-4" />
            ) : (
              <FolderPlus className="h-4 w-4" />
            )}
            {editingId !== null ? 'Save Category' : 'Create Category'}
          </button>
        </div>
      </form>

      <div className="overflow-hidden rounded-2xl border border-stone-200 bg-white shadow-xs lg:col-span-2">
        <table className="w-full text-left text-sm">
          <thead className="border-b border-stone-200 bg-stone-50 text-xs font-semibold uppercase tracking-wider text-stone-500">
            <tr>
              <th className="px-4 py-3">Category</th>
              <th className="px-4 py-3">Description</th>
              <th className="px-4 py-3 text-right">Actions</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-stone-100">
            {categories.map((cat) => (
              <tr key={cat.id} className="hover:bg-stone-50/70">
                <td className="px-4 py-3 font-semibold text-stone-900">{cat.name}</td>
                <td className="px-4 py-3 text-xs text-stone-600">{cat.description || '—'}</td>
                <td className="px-4 py-3 text-right">
                  <div className="inline-flex gap-2">
                    <button
                      type="button"
                      onClick={() => {
                        setEditingId(cat.id)
                        setName(cat.name)
                        setDescription(cat.description || '')
                      }}
                      className="rounded-lg border border-stone-200 p-1.5 text-stone-600 hover:bg-stone-100"
                      aria-label={`Edit ${cat.name}`}
                    >
                      <Edit3 className="h-3.5 w-3.5" />
                    </button>
                    <button
                      type="button"
                      disabled={busyId === cat.id}
                      onClick={() => void handleDelete(cat)}
                      className="rounded-lg border border-red-200 p-1.5 text-red-700 hover:bg-red-50 disabled:opacity-60"
                      aria-label={`Delete ${cat.name}`}
                    >
                      {busyId === cat.id ? (
                        <Loader2 className="h-3.5 w-3.5 animate-spin" />
                      ) : (
                        <Trash2 className="h-3.5 w-3.5" />
                      )}
                    </button>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  )
}
