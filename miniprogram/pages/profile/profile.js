const app = getApp();

Page({
  data: {
    userInfo: null,
    fitnessGoal: 'BALANCED',
    showGoalPicker: false,
    goals: [
      { value: 'FAT_LOSS', label: '减脂', icon: '🔥', desc: '高蛋白、低碳水，适合减脂人群' },
      { value: 'MUSCLE_GAIN', label: '增肌', icon: '💪', desc: '高蛋白、高碳水，适合增肌人群' },
      { value: 'BALANCED', label: '均衡', icon: '⚖️', desc: '均衡营养，适合一般健康人群' }
    ],
    statistics: {
      totalMeals: 42,
      totalCalories: 85680,
      avgHealthScore: 72,
      streakDays: 7
    },
    menuItems: [
      { id: 'goal', icon: '🎯', title: '健身目标', value: '均衡', arrow: true },
      { id: 'stats', icon: '📊', title: '数据统计', value: '', arrow: true },
      { id: 'reminders', icon: '🔔', title: '提醒设置', value: '', arrow: true },
      { id: 'about', icon: 'ℹ️', title: '关于我们', value: '', arrow: true },
      { id: 'feedback', icon: '💬', title: '意见反馈', value: '', arrow: true }
    ]
  },

  onLoad() {
    console.log('个人中心页面加载');
    this.loadUserInfo();
  },

  onShow() {
    this.loadUserInfo();
  },

  loadUserInfo() {
    const openId = wx.getStorageSync('openId');
    const fitnessGoal = wx.getStorageSync('fitnessGoal') || 'BALANCED';
    
    const userInfo = {
      nickname: wx.getStorageSync('nickname') || '美食探索者',
      avatar: wx.getStorageSync('avatar') || '',
      openId: openId
    };

    this.setData({
      userInfo,
      fitnessGoal
    });

    this.updateGoalMenuValue(fitnessGoal);
  },

  updateGoalMenuValue(goal) {
    const goalLabels = {
      'FAT_LOSS': '减脂',
      'MUSCLE_GAIN': '增肌',
      'BALANCED': '均衡'
    };

    const menuItems = this.data.menuItems.map(item => {
      if (item.id === 'goal') {
        return { ...item, value: goalLabels[goal] || '均衡' };
      }
      return item;
    });

    this.setData({ menuItems });
  },

  chooseAvatar() {
    const that = this;
    
    wx.chooseMedia({
      count: 1,
      mediaType: ['image'],
      sourceType: ['camera', 'album'],
      success: function(res) {
        const tempFilePath = res.tempFiles[0].tempFilePath;
        that.setData({
          'userInfo.avatar': tempFilePath
        });
        wx.setStorageSync('avatar', tempFilePath);
        wx.showToast({
          title: '头像已更新',
          icon: 'success'
        });
      },
      fail: function(err) {
        console.error('选择头像失败', err);
      }
    });
  },

  editNickname() {
    const that = this;
    
    wx.showModal({
      title: '修改昵称',
      editable: true,
      placeholderText: '请输入新昵称',
      success: function(res) {
        if (res.confirm && res.content) {
          that.setData({
            'userInfo.nickname': res.content
          });
          wx.setStorageSync('nickname', res.content);
          wx.showToast({
            title: '昵称已更新',
            icon: 'success'
          });
        }
      }
    });
  },

  showGoalPicker() {
    this.setData({ showGoalPicker: true });
  },

  hideGoalPicker() {
    this.setData({ showGoalPicker: false });
  },

  selectGoal(e) {
    const goal = e.currentTarget.dataset.goal;
    console.log('选择健身目标:', goal);
    
    this.setData({
      fitnessGoal: goal,
      showGoalPicker: false
    });

    wx.setStorageSync('fitnessGoal', goal);
    app.globalData.fitnessGoal = goal;

    this.updateGoalMenuValue(goal);

    this.updateUserGoalOnServer(goal);

    wx.showToast({
      title: '目标已更新',
      icon: 'success'
    });
  },

  async updateUserGoalOnServer(goal) {
    try {
      const openId = await app.getOpenId();
      
      await app.request({
        url: '/user/goal',
        method: 'POST',
        data: {
          openId: openId,
          goal: goal
        }
      });
      
      console.log('健身目标已同步到服务器');
    } catch (error) {
      console.error('同步健身目标失败', error);
    }
  },

  onMenuTap(e) {
    const menuId = e.currentTarget.dataset.id;
    console.log('点击菜单:', menuId);

    switch (menuId) {
      case 'goal':
        this.showGoalPicker();
        break;
      case 'stats':
        wx.showToast({
          title: '功能开发中',
          icon: 'none'
        });
        break;
      case 'reminders':
        wx.showToast({
          title: '功能开发中',
          icon: 'none'
        });
        break;
      case 'about':
        wx.showToast({
          title: '功能开发中',
          icon: 'none'
        });
        break;
      case 'feedback':
        wx.showToast({
          title: '功能开发中',
          icon: 'none'
        });
        break;
      default:
        break;
    }
  },

  getGoalLabel(goal) {
    const labels = {
      'FAT_LOSS': '减脂',
      'MUSCLE_GAIN': '增肌',
      'BALANCED': '均衡'
    };
    return labels[goal] || '均衡';
  },

  clearCache() {
    wx.showModal({
      title: '清除缓存',
      content: '确定要清除所有本地缓存数据吗？',
      success: function(res) {
        if (res.confirm) {
          wx.clearStorageSync();
          wx.showToast({
            title: '缓存已清除',
            icon: 'success'
          });
        }
      }
    });
  },

  shareApp() {
    wx.showShareMenu({
      withShareTicket: true,
      menus: ['shareAppMessage', 'shareTimeline']
    });
  },

  onShareAppMessage() {
    return {
      title: '智荟食光 - 智能饮食分析',
      path: '/pages/index/index'
    };
  }
});
