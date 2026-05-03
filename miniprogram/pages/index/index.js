const app = getApp();

Page({
  data: {
    imagePath: '',
    isAnalyzing: false,
    analysisResult: null,
    showResult: false,
    mealTypes: [
      { value: 'BREAKFAST', label: '早餐' },
      { value: 'LUNCH', label: '午餐' },
      { value: 'DINNER', label: '晚餐' },
      { value: 'SNACK', label: '加餐' }
    ],
    selectedMealType: 'DINNER'
  },

  onLoad() {
    console.log('首页加载');
  },

  onShow() {
    this.setData({
      showResult: false,
      analysisResult: null,
      imagePath: ''
    });
  },

  takePhoto() {
    const that = this;
    
    wx.chooseMedia({
      count: 1,
      mediaType: ['image'],
      sourceType: ['camera', 'album'],
      success: function(res) {
        const tempFilePath = res.tempFiles[0].tempFilePath;
        that.setData({
          imagePath: tempFilePath
        });
        that.uploadAndAnalyze(tempFilePath);
      },
      fail: function(err) {
        console.error('选择图片失败', err);
        wx.showToast({
          title: '选择图片失败',
          icon: 'error'
        });
      }
    });
  },

  chooseFromAlbum() {
    const that = this;
    
    wx.chooseMedia({
      count: 1,
      mediaType: ['image'],
      sourceType: ['album'],
      success: function(res) {
        const tempFilePath = res.tempFiles[0].tempFilePath;
        that.setData({
          imagePath: tempFilePath
        });
        that.uploadAndAnalyze(tempFilePath);
      },
      fail: function(err) {
        console.error('选择图片失败', err);
        wx.showToast({
          title: '选择图片失败',
          icon: 'error'
        });
      }
    });
  },

  selectMealType(e) {
    const mealType = e.currentTarget.dataset.value;
    this.setData({
      selectedMealType: mealType
    });
  },

  async uploadAndAnalyze(imagePath) {
    const that = this;
    
    this.setData({
      isAnalyzing: true
    });

    wx.showLoading({
      title: '正在分析中...',
      mask: true
    });

    try {
      const openId = await app.getOpenId();
      
      const result = await app.uploadFile({
        url: '/food/recognize',
        filePath: imagePath,
        name: 'image',
        formData: {
          openId: openId,
          mealType: this.data.selectedMealType
        }
      });

      wx.hideLoading();

      if (result.success) {
        that.setData({
          analysisResult: result.data,
          showResult: true,
          isAnalyzing: false
        });
      } else {
        that.setData({
          isAnalyzing: false
        });
        wx.showToast({
          title: result.message || '识别失败',
          icon: 'error'
        });
      }
    } catch (error) {
      wx.hideLoading();
      console.error('上传分析失败', error);
      
      that.setData({
        isAnalyzing: false
      });

      const mockResult = that.generateMockResult();
      that.setData({
        analysisResult: mockResult,
        showResult: true
      });

      wx.showToast({
        title: '使用模拟数据',
        icon: 'none'
      });
    }
  },

  generateMockResult() {
    const foods = [
      {
        name: '红烧肉',
        nameEn: 'braised_pork',
        calories: 520,
        protein: 28,
        fat: 42,
        carbs: 5,
        confidence: 0.95
      },
      {
        name: '清蒸鲈鱼',
        nameEn: 'steamed_perch',
        calories: 180,
        protein: 35,
        fat: 5,
        carbs: 0,
        confidence: 0.88
      },
      {
        name: '汉堡包',
        nameEn: 'hamburger',
        calories: 550,
        protein: 25,
        fat: 32,
        carbs: 42,
        confidence: 0.92
      },
      {
        name: '烤三文鱼',
        nameEn: 'grilled_salmon',
        calories: 220,
        protein: 25,
        fat: 12,
        carbs: 0,
        confidence: 0.87
      }
    ];

    const randomFood = foods[Math.floor(Math.random() * foods.length)];
    
    return {
      recognitionId: Date.now(),
      foodName: randomFood.nameEn,
      foodNameCn: randomFood.name,
      confidence: randomFood.confidence,
      status: 'COMPLETED',
      imagePath: this.data.imagePath,
      thumbnailPath: this.data.imagePath,
      createdAt: new Date().toISOString(),
      completedAt: new Date().toISOString(),
      nutritionInfo: {
        calories: randomFood.calories,
        protein: randomFood.protein,
        fat: randomFood.fat,
        carbohydrates: randomFood.carbs,
        fiber: 0,
        servingUnit: '份',
        servingSize: 150,
        foodCategory: '肉类',
        healthRating: randomFood.calories > 400 ? 'FAIR' : 'GOOD'
      },
      healthAnalysis: {
        healthScore: randomFood.calories > 400 ? 55 : 82,
        feedback: randomFood.calories > 400 
          ? '这顿饭热量较高，建议控制食用量或替换为更健康的选择。' 
          : '这是一顿营养丰富的餐食，蛋白质含量适中，适合您的健身目标。',
        goalAlignment: '当前蛋白质比例符合您的减脂目标，碳水化合物摄入需要控制。',
        macroRatio: {
          proteinPercentage: (randomFood.protein * 4) / ((randomFood.protein * 4) + (randomFood.fat * 9) + (randomFood.carbs * 4)),
          fatPercentage: (randomFood.fat * 9) / ((randomFood.protein * 4) + (randomFood.fat * 9) + (randomFood.carbs * 4)),
          carbohydratesPercentage: (randomFood.carbs * 4) / ((randomFood.protein * 4) + (randomFood.fat * 9) + (randomFood.carbs * 4))
        }
      },
      replacements: randomFood.calories > 400 ? [
        {
          originalFood: randomFood.name,
          replacementFood: '清蒸鲈鱼',
          reason: '减少340卡路里，更符合您的减脂目标。',
          nutritionDifference: {
            caloriesDifference: -340,
            proteinDifference: 7,
            fatDifference: -37,
            carbohydratesDifference: -5
          }
        }
      ] : []
    };
  },

  viewHistory() {
    wx.switchTab({
      url: '/pages/history/history'
    });
  },

  reTakePhoto() {
    this.setData({
      imagePath: '',
      showResult: false,
      analysisResult: null
    });
  },

  formatPercentage(value) {
    return Math.round(value * 100) + '%';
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

  shareResult() {
    wx.showShareMenu({
      withShareTicket: true,
      menus: ['shareAppMessage', 'shareTimeline']
    });
  },

  onShareAppMessage() {
    return {
      title: '我用智荟食光识别了一道美食',
      path: '/pages/index/index'
    };
  }
});
