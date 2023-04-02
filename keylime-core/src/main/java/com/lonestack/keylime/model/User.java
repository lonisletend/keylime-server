package com.lonestack.keylime.model;

import java.io.Serializable;

/**
 * @author 
 * 用户表
 */
public class User implements Serializable {
    /**
     * 主键Id
     */
    private Long id;

    /**
     * 用户名
     */
    private String username;

    /**
     * 密码(hash)
     */
    private String password;

    /**
     * 邮箱
     */
    private String email;

    /**
     * 用户简介
     */
    private String about;

    /**
     * 用户角色 0=admin 1=visitor
     */
    private Integer group;

    /**
     * 上次登录时间 timestamp 毫秒
     */
    private Long last;

    /**
     *  用户标记
     */
    private String mark;

    /**
     * 创建时间 timestamp 毫秒
     */
    private Long ct;

    /**
     * 更新时间 timestamp 毫秒
     */
    private Long ut;

    /**
     * 删除标记 0=未删除， 1=已删除
     */
    private Integer isDeleted;

    private static final long serialVersionUID = 1L;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getAbout() {
        return about;
    }

    public void setAbout(String about) {
        this.about = about;
    }

    public Integer getGroup() {
        return group;
    }

    public void setGroup(Integer group) {
        this.group = group;
    }

    public Long getLast() {
        return last;
    }

    public void setLast(Long last) {
        this.last = last;
    }

    public String getMark() {
        return mark;
    }

    public void setMark(String mark) {
        this.mark = mark;
    }

    public Long getCt() {
        return ct;
    }

    public void setCt(Long ct) {
        this.ct = ct;
    }

    public Long getUt() {
        return ut;
    }

    public void setUt(Long ut) {
        this.ut = ut;
    }

    public Integer getIsDeleted() {
        return isDeleted;
    }

    public void setIsDeleted(Integer isDeleted) {
        this.isDeleted = isDeleted;
    }
}