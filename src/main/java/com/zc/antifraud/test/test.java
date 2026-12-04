package com.zc.antifraud.test;

import java.util.HashMap;
import java.util.Map;

public class test {

    public static void main(String[] args) {
//        System.out.println("要想办法牛逼");
//        System.out.println("还是要工作，不然不在状态");
        System.out.println(lengthOfLongestSubstring("abcabcbb"));
    }


    /**
     * 计算给定字符串中不含重复字符的最长子串的长度
     *
     * @param s 输入的字符串
     * @return 不含重复字符的最长子串的长度
     */
    public static int lengthOfLongestSubstring(String s) {
        // 记录每个字符最近一次出现的索引位置
        Map<Character, Integer> map = new HashMap<>();
        int maxLen = 0, left = 0;

        // 滑动窗口右边界逐步右移，维护一个无重复字符的窗口
        for (int right = 0; right < s.length(); right++) {
            char c = s.charAt(right);
            // 如果字符在窗口内出现过，且位置 >= left，跳过left
            if (map.containsKey(c) && map.get(c) >= left) {
                left = map.get(c) + 1;
            }
            map.put(c, right);  // 更新字符最新位置
            // 更新当前窗口的最大无重复子串长度
            maxLen = Math.max(maxLen, right - left + 1);
        }
        return maxLen;
    }
}
