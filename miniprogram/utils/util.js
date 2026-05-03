const formatTime = date => {
  const year = date.getFullYear()
  const month = date.getMonth() + 1
  const day = date.getDate()
  const hour = date.getHours()
  const minute = date.getMinutes()
  const second = date.getSeconds()

  return `${[year, month, day].map(formatNumber).join('/')} ${[hour, minute, second].map(formatNumber).join(':')}`
}

const formatNumber = n => {
  n = n.toString()
  return n[1] ? n : `0${n}`
}

const formatDate = (date, format = 'YYYY-MM-DD') => {
  if (!date) return ''
  
  const d = new Date(date)
  const year = d.getFullYear()
  const month = d.getMonth() + 1
  const day = d.getDate()
  const hours = d.getHours()
  const minutes = d.getMinutes()
  const seconds = d.getSeconds()

  return format
    .replace('YYYY', year)
    .replace('MM', formatNumber(month))
    .replace('DD', formatNumber(day))
    .replace('HH', formatNumber(hours))
    .replace('mm', formatNumber(minutes))
    .replace('ss', formatNumber(seconds))
}

const formatRelativeTime = date => {
  if (!date) return ''
  
  const now = new Date()
  const target = new Date(date)
  const diff = now - target
  
  const minute = 60 * 1000
  const hour = 60 * minute
  const day = 24 * hour
  const week = 7 * day
  
  if (diff < minute) {
    return '刚刚'
  } else if (diff < hour) {
    return Math.floor(diff / minute) + '分钟前'
  } else if (diff < day) {
    return Math.floor(diff / hour) + '小时前'
  } else if (diff < week) {
    return Math.floor(diff / day) + '天前'
  } else {
    return formatDate(date, 'MM-DD')
  }
}

const formatCalories = calories => {
  if (!calories) return '0'
  if (calories >= 1000) {
    return (calories / 1000).toFixed(1) + 'k'
  }
  return Math.round(calories).toString()
}

const formatPercentage = (value, total) => {
  if (!total || total === 0) return '0%'
  return Math.round((value / total) * 100) + '%'
}

const getHealthRatingColor = rating => {
  const colors = {
    'EXCELLENT': '#4CAF50',
    'GOOD': '#8BC34A',
    'FAIR': '#FF9800',
    'POOR': '#F44336'
  }
  return colors[rating] || '#999999'
}

const getHealthRatingText = rating => {
  const texts = {
    'EXCELLENT': '优秀',
    'GOOD': '良好',
    'FAIR': '一般',
    'POOR': '较差'
  }
  return texts[rating] || '未知'
}

const getMealTypeText = type => {
  const texts = {
    'BREAKFAST': '早餐',
    'LUNCH': '午餐',
    'DINNER': '晚餐',
    'SNACK': '加餐'
  }
  return texts[type] || type
}

const getFitnessGoalText = goal => {
  const texts = {
    'FAT_LOSS': '减脂',
    'MUSCLE_GAIN': '增肌',
    'BALANCED': '均衡'
  }
  return texts[goal] || '均衡'
}

const debounce = (fn, delay = 300) => {
  let timer = null
  return function (...args) {
    if (timer) clearTimeout(timer)
    timer = setTimeout(() => {
      fn.apply(this, args)
    }, delay)
  }
}

const throttle = (fn, delay = 300) => {
  let last = 0
  return function (...args) {
    const now = Date.now()
    if (now - last >= delay) {
      last = now
      fn.apply(this, args)
    }
  }
}

const showToast = (title, icon = 'none', duration = 2000) => {
  wx.showToast({
    title,
    icon,
    duration
  })
}

const showLoading = (title = '加载中...') => {
  wx.showLoading({
    title,
    mask: true
  })
}

const hideLoading = () => {
  wx.hideLoading()
}

const showModal = (title, content, showCancel = true) => {
  return new Promise((resolve, reject) => {
    wx.showModal({
      title,
      content,
      showCancel,
      success: res => {
        resolve(res.confirm)
      },
      fail: reject
    })
  })
}

const getStorage = key => {
  try {
    const value = wx.getStorageSync(key)
    return value
  } catch (e) {
    console.error('获取存储失败', e)
    return null
  }
}

const setStorage = (key, value) => {
  try {
    wx.setStorageSync(key, value)
    return true
  } catch (e) {
    console.error('设置存储失败', e)
    return false
  }
}

const removeStorage = key => {
  try {
    wx.removeStorageSync(key)
    return true
  } catch (e) {
    console.error('移除存储失败', e)
    return false
  }
}

module.exports = {
  formatTime,
  formatDate,
  formatRelativeTime,
  formatCalories,
  formatPercentage,
  getHealthRatingColor,
  getHealthRatingText,
  getMealTypeText,
  getFitnessGoalText,
  debounce,
  throttle,
  showToast,
  showLoading,
  hideLoading,
  showModal,
  getStorage,
  setStorage,
  removeStorage
}
