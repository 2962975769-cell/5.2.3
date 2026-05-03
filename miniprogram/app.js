App({
  globalData: {
    userInfo: null,
    openId: null,
    baseUrl: 'http://localhost:8080/api',
    fitnessGoal: 'BALANCED'
  },

  onLaunch() {
    console.log('智荟食光小程序启动');
    this.checkLoginStatus();
    this.loadUserSettings();
  },

  checkLoginStatus() {
    const openId = wx.getStorageSync('openId');
    if (openId) {
      this.globalData.openId = openId;
      console.log('已登录，openId:', openId);
    } else {
      console.log('未登录，需要获取openId');
    }
  },

  loadUserSettings() {
    const fitnessGoal = wx.getStorageSync('fitnessGoal');
    if (fitnessGoal) {
      this.globalData.fitnessGoal = fitnessGoal;
    }
  },

  login() {
    return new Promise((resolve, reject) => {
      wx.login({
        success: (res) => {
          if (res.code) {
            console.log('登录成功，code:', res.code);
            const mockOpenId = 'mock_openid_' + Date.now();
            this.globalData.openId = mockOpenId;
            wx.setStorageSync('openId', mockOpenId);
            resolve(mockOpenId);
          } else {
            reject(new Error('登录失败'));
          }
        },
        fail: (err) => {
          reject(err);
        }
      });
    });
  },

  request(options) {
    return new Promise((resolve, reject) => {
      const url = this.globalData.baseUrl + options.url;
      
      wx.request({
        url: url,
        method: options.method || 'GET',
        data: options.data || {},
        header: {
          'Content-Type': 'application/json',
          ...options.header
        },
        success: (res) => {
          if (res.statusCode === 200) {
            resolve(res.data);
          } else {
            reject(new Error('请求失败: ' + res.statusCode));
          }
        },
        fail: (err) => {
          reject(err);
        }
      });
    });
  },

  uploadFile(options) {
    return new Promise((resolve, reject) => {
      const url = this.globalData.baseUrl + options.url;
      
      wx.uploadFile({
        url: url,
        filePath: options.filePath,
        name: options.name || 'file',
        formData: options.formData || {},
        success: (res) => {
          if (res.statusCode === 200) {
            try {
              const data = JSON.parse(res.data);
              resolve(data);
            } catch (e) {
              resolve(res.data);
            }
          } else {
            reject(new Error('上传失败: ' + res.statusCode));
          }
        },
        fail: (err) => {
          reject(err);
        }
      });
    });
  },

  getOpenId() {
    if (!this.globalData.openId) {
      return this.login();
    }
    return Promise.resolve(this.globalData.openId);
  }
});
