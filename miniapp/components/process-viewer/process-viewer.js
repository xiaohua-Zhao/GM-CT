Component({
  properties: {
    show: { type: Boolean, value: false },
    title: { type: String, value: '查看工序' },
    subtitle: { type: String, value: '' },
    rows: { type: Array, value: [] },
    loading: { type: Boolean, value: false },
    emptyText: { type: String, value: '暂无工序信息' }
  },
  methods: {
    // 阻止点击与滚动穿透到弹层后面的页面
    noop() {},
    onMaskTap() {
      this.triggerEvent('close')
    }
  }
})
