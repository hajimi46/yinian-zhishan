import type { Directive, DirectiveBinding } from 'vue'
import { useUserStore } from '@/stores/user'

/** v-perm="'activity:edit:create'"：无权限则移除元素（不是禁用） */
export const permDirective: Directive<HTMLElement, string | string[]> = {
  mounted(el: HTMLElement, binding: DirectiveBinding<string | string[]>) {
    apply(el, binding.value)
  },
  updated(el: HTMLElement, binding: DirectiveBinding<string | string[]>) {
    apply(el, binding.value)
  }
}

function apply(el: HTMLElement, value: string | string[]) {
  const store = useUserStore()
  const codes = Array.isArray(value) ? value : [value]
  const allowed = codes.some((c) => store.hasPerm(c))
  if (!allowed) {
    el.parentNode?.removeChild(el)
  }
}

export default permDirective
