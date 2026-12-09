package com.dev.quikkkk.modules.management.service;
public enum ProfessionalAutomationCondition {
 LOW_ADHERENCE, NO_EXECUTION, LONG_INACTIVITY, ACTIVITY_DROP, ZERO_ADHERENCE, NO_ASSESSMENT, GOAL_AT_RISK;
 public static boolean known(String value){if(value==null||value.isBlank())return true;try{valueOf(value);return true;}catch(Exception e){return false;}}
}