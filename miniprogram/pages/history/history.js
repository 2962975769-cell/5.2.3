const app = getApp();

Page({
  data: {
    historyList: [],
    loading: false,
    hasMore: true,
    page: 0,
    pageSize: 20,
    selectedDate: null,
    showDatePicker: false,
    mealTypes: {
      'BREAKFAST': '早餐',
      'LUNCH': '午餐',
      'DINNER': '晚餐',
      'SNACK': '加餐'
    }
  },

  onLoad() {
    console.log('历史记录页面加载');
  },

  onShow() {
    this.setData({
      page: 0,
      historyList: [],
      hasMore: true
    });
    this.loadHistory();
  },

  async loadHistory() {
    if (this.data.loading || !this.data.hasMore) return;

    this.setData({ loading: true });

    wx.showLoading({ title: '加载中...' });

    try {
      const openId = await app.getOpenId();
      
      const result = await app.request({
        url: '/food/history',
        method: 'GET',
        data: {
          openId: openId,
          page: this.data.page,
          size: this.data.pageSize
        }
      });

      wx.hideLoading();

      if (result.success) {
        const newList = result.data || [];
        const historyList = [...this.data.historyList, ...newList];
        
        this.setData({
          historyList: historyList,
          page: this.data.page + 1,
          hasMore: newList.length === this.data.pageSize,
          loading: false
        });

        if (historyList.length === 0) {
          this.loadMockData();
        }
      } else {
        this.setData({ loading: false });
        this.loadMockData();
      }
    } catch (error) {
      console.error('加载历史记录失败', error);
      wx.hideLoading();
      this.setData({ loading: false });
      this.loadMockData();
    }
  },

  loadMockData() {
    const mockHistory = [
      {
        id: 1,
        foodName: 'hamburger',
        foodNameCn: '汉堡包',
        confidence: 0.92,
        status: 'COMPLETED',
        imagePath: '',
        thumbnailPath: '',
        createdAt: new Date(Date.now() - 3600000).toISOString(),
        completedAt: new Date(Date.now() - 3500000).toISOString(),
        calories: 550,
        protein: 25,
        fat: 32,
        carbs: 42,
        healthRating: 'FAIR'
      },
      {
        id: 2,
        foodName: 'grilled_salmon',
        foodNameCn: '烤三文鱼',
        confidence: 0.87,
        status: 'COMPLETED',
        imagePath: '',
        thumbnailPath: '',
        createdAt: new Date(Date.now() - 86400000).toISOString(),
        completedAt: new Date(Date.now() - 86300000).toISOString(),
        calories: 220,
        protein: 25,
        fat: 12,
        carbs: 0,
        healthRating: 'EXCELLENT'
      },
      {
        id: 3,
        foodName: 'apple_pie',
        foodNameCn: '苹果派',
        confidence: 0.85,
        status: 'COMPLETED',
        imagePath: '',
        thumbnailPath: '',
        createdAt: new Date(Date.now() - 172800000).toISOString(),
        completedAt: new Date(Date.now() - 172700000).toISOString(),
        calories: 350,
        protein: 3.5,
        fat: 16,
        carbs: 48,
        healthRating: 'FAIR'
      },
      {
        id: 4,
        foodName: 'steak',
        foodNameCn: '牛排',
        confidence: 0.90,
        status: 'COMPLETED',
        imagePath: '',
        thumbnailPath: '',
        createdAt: new Date(Date.now() - 259200000).toISOString(),
        completedAt: new Date(Date.now() - 259100000).toISOString(),
        calories: 320,
        protein: 32,
        fat: 20,
        carbs: 0,
        healthRating: 'GOOD'
      }
    ];

    this.setData({
      historyList: mockHistory,
      hasMore: false
    });
  },

  onReachBottom() {
    if (this.data.hasMore && !this.data.loading) {
      this.loadHistory();
    }
  },

  onPullDownRefresh() {
    this.setData({
      page: 0,
      historyList: [],
      hasMore: true
    });
    this.loadHistory().then(() => {
      wx.stopPullDownRefresh();
    });
  },

  viewDetail(e) {
    const item = e.currentTarget.dataset.item;
    console.log('查看详情', item);
    
    wx.showToast({
      title: '功能开发中',
      icon: 'none'
    });
  },

  formatDate(dateString) {
    if (!dateString) return '';
    const date = new Date(dateString);
    const now = new Date();
    const diff = now - date;
    
    if (diff < 60000) return '刚刚';
    if (diff < 3600000) return Math.floor(diff / 60000) + '分钟前';
    if (diff < 86400000) return Math.floor(diff / 3600000) + '小时前';
    if (diff < 604800000) return Math.floor(diff / 86400000) + '天前';
    
    return `${date.getMonth() + 1}/${date.getDate()}`;
  },

  getHealthRatingColor(rating) {
    const colors = {
      'EXCELLENT': '#4CAF50',
      'GOOD': '#8BC34A',
      'FAIR': '#FF9800',
      'POOR': '#F44336'
    };
    return colors[rating] || '#999999';
  },

  getHealthRatingText(rating) {
    const texts = {
      'EXCELLENT': '优秀',
      'GOOD': '良好',
      'FAIR': '一般',
      'POOR': '较差'
    };
    return texts[rating] || '未知';
  },

  showDatePicker() {
    this.setData({ showDatePicker: true });
  },

  hideDatePicker() {
    this.setData({ showDatePicker: false });
  },

  onDateChange(e) {
    const value = e.detail.value;
    this.setData({
      selectedDate: value,
      showDatePicker: false
    });
    console.log('选择日期:', value);
  },

  clearFilter() {
    this.setData({
      selectedDate: null,
      page: 0,
      historyList: [],
      hasMore: true
    });
    this.loadHistory();
  },

  getStatistics() {
    const historyList = this.data.historyList;
    if (historyList.length === 0) return null;

    let totalCalories = 0;
    let totalProtein = 0;
    let totalFat = 0;
    let totalCarbs = 0;
    let excellentCount = 0;
    let goodCount = 0;

    historyList.forEach(item => {
      totalCalories += item.calories || 0;
      totalProtein += item.protein || 0;
      totalFat += item.fat || 0;
      totalCarbs += item.carbs || 0;
      
      if (item.healthRating === 'EXCELLENT') excellentCount++;
      if (item.healthRating === 'GOOD') goodCount++;
    });

    const avgCalories = Math.round(totalCalories / historyList.length);
    const healthRate = Math.round(((excellentCount + goodCount) / historyList.length) * 100);

    return {
      totalRecords: historyList.length,
      avgCalories,
      healthRate,
      excellentCount,
      goodCount
    };
  }
});
