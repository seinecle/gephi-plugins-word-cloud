package org.gephi.plugins.aiassistant.mcp;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public final class McpSecurity {
    private McpSecurity() { }
    public static boolean isLoopbackHost(String host){if(host==null||host.isBlank())return false;String name=host.trim().toLowerCase();if(name.startsWith("[")){int end=name.indexOf(']');if(end<0)return false;name=name.substring(1,end);}else{int colon=name.lastIndexOf(':');if(colon>0)name=name.substring(0,colon);}return name.equals("127.0.0.1")||name.equals("localhost")||name.equals("::1");}
    public static boolean authorized(String authorization,char[] expected){if(authorization==null||!authorization.startsWith("Bearer "))return false;byte[] actual=authorization.substring(7).getBytes(StandardCharsets.UTF_8);byte[] wanted=new String(expected).getBytes(StandardCharsets.UTF_8);try{return MessageDigest.isEqual(actual,wanted);}finally{java.util.Arrays.fill(actual,(byte)0);java.util.Arrays.fill(wanted,(byte)0);}}
}
