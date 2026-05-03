const app = getApp();

Page({
  data: {
    reportData: null,
    loading: false,
    weekDates: [],
    currentWeekIndex: 0,
    chartData: null
  },

  onLoad() {
    console.log('健康周报页面加载');
    this.initWeekDates();
  },

  onShow() {
    this.loadReportData();
  },

  initWeekDates() {
    const weekDates = [];
    const today = new Date();
    
    for (let i = 0; i < 4; i++) {
      const endDate = new Date(today);
      endDate.setDate(today.getDate() - i * 7);
      
      const startDate = new Date(endDate);
      startDate.setDate(endDate.getDate() - 6);
      
      weekDates.push({
        startDate: this.formatDate(startDate),
        endDate: this.formatDate(endDate),
        label: i === 0 ? '本周' : `第${i + 1}周`
      });
    }
    
    this.setData({ weekDates });
  },

  formatDate(date) {
    const month = date.getMonth() + 1;
    const day = date.getDate();
    return `${month}月${day}日`;
  },

  async loadReportData() {
    this.setData({ loading: true });
    
    wx.showLoading({ title: '加载中...' });

    try {
      const openId = await app.getOpenId();
      
      const result = await app.request({
        url: '/food/weekly-report',
        method: 'GET',
        data: {
          openId: openId
        }
      });

      wx.hideLoading();

      if (result.success && result.data) {
        this.setData({
          reportData: result.data,
          loading: false
        });
        this.generateChartData(result.data);
      } else {
        this.setData({ loading: false });
        this.loadMockData();
      }
    } catch (error) {
      console.error('加载周报失败', error);
      wx.hideLoading();
      this.setData({ loading: false });
      this.loadMockData();
    }
  },

  loadMockData() {
    const mockReport = {
      startDate: '5月1日',
      endDate: '5月7日',
      totalCalories: 14500,
      avgDailyCalories: 2071,
      targetCalories: 2000,
      totalProtein: 840,
      avgDailyProtein: 120,
      targetProtein: 100,
      totalFat: 525,
      avgDailyFat: 75,
      targetFat: 67,
      totalCarbs: 1750,
      avgDailyCarbs: 250,
      targetCarbs: 250,
      mealCount: 21,
      healthScore: 72,
      healthTrend: 'up',
      excellentMeals: 8,
      goodMeals: 9,
      fairMeals: 3,
      poorMeals: 1,
      dailyData: [
        { date: '周一', calories: 1950, protein: 115, fat: 70, carbs: 240 },
        { date: '周二', calories: 2100, protein: 125, fat: 78, carbs: 255 },
        { date: '周三', calories: 1880, protein: 110, fat: 68, carbs: 230 },
        { date: '周四', calories: 2200, protein: 130, fat: 80, carbs: 265 },
        { date: '周五', calories: 2050, protein: 120, fat: 75, carbs: 250 },
        { date: '周六', calories: 2150, protein: 125, fat: 78, carbs: 260 },
        { date: '周日', calories: 2170, protein: 115, fat: 76, carbs: 250 }
      ],
      suggestions: [
        '整体热量摄入接近目标，继续保持！',
        '蛋白质摄入充足，有助于肌肉维持',
        '周末的一餐评分较低，建议注意选择',
        '可以增加膳食纤维的摄入'
      ],
      achievements: [
        { icon: '🔥', title: '连续7天打卡', desc: '保持良好的记录习惯' },
        { icon: '🥗', title: '健康餐占比72%', desc: '大多数选择都很健康' },
        { icon: '💪', title: '蛋白质达标', desc: '肌肉增长有保障' }
      ]
    };

    this.setData({
      reportData: mockReport
    });
    this.generateChartData(mockReport);
  },

  generateChartData(reportData) {
    if (!reportData || !reportData.dailyData) return;

    const categories = reportData.dailyData.map(item => item.date);
    const calories = reportData.dailyData.map(item => item.calories);
    const protein = reportData.dailyData.map(item => item.protein);
    const carbs = reportData.dailyData.map(item => item.carbs);
    const fat = reportData.dailyData.map(item => item.fat);

    this.setData({
      chartData: {
        categories,
        calories,
        protein,
        carbs,
        fat
      }
    });
  },

  switchWeek(e) {
    const index = e.currentTarget.dataset.index;
    this.setData({ currentWeekIndex: index });
    console.log('切换到第', index, '周');
  },

  getProgressColor(current, target) {
    const ratio = current / target;
    if (ratio >= 0.9 && ratio <= 1.1) return '#4CAF50';
    if (ratio >= 0.7 && ratio <= 1.3) return '#FF9800';
    return '#F44336';
  },

  getProgressWidth(current, target) {
    const ratio = current / target;
    return Math.min(100, Math.max(0, ratio * 100)) + '%';
  },

  getHealthScoreColor(score) {
    if (score >= 80) return '#4CAF50';
    if (score >= 60) return '#FF9800';
    return '#F44336';
  },

  getTrendIcon(trend) {
    if (trend === 'up') return '📈';
    if (trend === 'down') return '📉';
    return '➡️';
  },

  getTrendText(trend) {
    if (trend === 'up') return '上升趋势';
    if (trend === 'down') return '下降趋势';
    return '保持稳定';
  },

  shareReport() {
    wx.showShareMenu({
      withShareTicket: true,
      menus: ['shareAppMessage', 'shareTimeline']
    });
  },

  onShareAppMessage() {
    return {
      title: '查看我的健康周报',
      path: '/pages/report/report'
    };
  },

  viewDetail(type) {
    wx.showToast({
      title: '功能开发中',
      icon: 'none'
    });
  }
});
