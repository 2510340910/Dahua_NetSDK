package com.netsdk.demo.frame;

import java.io.File;

import com.netsdk.common.CaseMenu;
import com.netsdk.lib.NetSDKLib;
import com.netsdk.lib.NetSDKLib.LLong;
import com.netsdk.lib.NetSDKLib.NET_DEVICEINFO_Ex;
import com.netsdk.lib.ToolKits;
import com.netsdk.lib.structure.DEV_EVENT_OPEN_INTELLI_INFO;
import com.netsdk.lib.structure.DEV_EVENT_GENEAL_ATTITUDE_INFO;
import com.netsdk.lib.structure.DEV_EVENT_OBJECT_NUM_DETECTION_INFO;
import java.util.Scanner;
import com.sun.jna.Pointer;
import com.sun.jna.ptr.IntByReference;

import static com.netsdk.lib.NetSDKLib.EVENT_IVS_OPEN_INTELLI;

public class RealplayEx {
	public static final NetSDKLib netSdk = NetSDKLib.NETSDK_INSTANCE;
	
	// 登陆句柄
    private static LLong loginHandle = new LLong(0);
    
	// 预览预览句柄
    private static LLong lRealHandle = new LLong(0);
    
    // 智能事件订阅句柄
    private static LLong m_attachHandle = new LLong(0);
    
    
    // 设备信息扩展
    private static NET_DEVICEINFO_Ex deviceInfo = new NET_DEVICEINFO_Ex();
	
	//private NET_TIME m_startTime = new NET_TIME(); // 开始时间
	//private NET_TIME m_stopTime = new NET_TIME(); // 结束时间
    
	public void InitTest(){
		// 初始化SDK库
        netSdk.CLIENT_Init(DisConnectCallBack.getInstance(), null);

        // 设置断线重连成功回调函数
        netSdk.CLIENT_SetAutoReconnect(HaveReConnectCallBack.getInstance(), null);
        
        //打开日志，可选
        NetSDKLib.LOG_SET_PRINT_INFO setLog = new NetSDKLib.LOG_SET_PRINT_INFO();
        String logPath = new File(".").getAbsoluteFile().getParent() + File.separator + "sdk_log" + File.separator + "sdk.log";
        setLog.bSetFilePath = 1;
        System.arraycopy(logPath.getBytes(), 0, setLog.szLogFilePath, 0, logPath.getBytes().length);
        setLog.bSetPrintStrategy = 1;
        setLog.nPrintStrategy = 0;
        if (!netSdk.CLIENT_LogOpen(setLog)){
            System.err.println("Open SDK Log Failed!!!");
        }        

	}
	
	public static void Login(String m_strIp,int m_nPort,String m_strUser,String m_strPassword ){

		 // 登陆设备
        int nSpecCap = NetSDKLib.EM_LOGIN_SPAC_CAP_TYPE.EM_LOGIN_SPEC_CAP_TCP;    // TCP登入
        IntByReference nError = new IntByReference(0);
        loginHandle = netSdk.CLIENT_LoginEx2(m_strIp, m_nPort, m_strUser,
        		m_strPassword ,nSpecCap, null, deviceInfo, nError);
        if (loginHandle.longValue() != 0) {
            System.out.printf("Login Device[%s] Success!\n", m_strIp);             
        }
        else {
        	System.err.printf("Login Device[%s] Fail.Error[0x%x]\n", m_strIp, netSdk.CLIENT_GetLastError()); 
            LoginOut();
        }
	}
	public static void realplay(){
		lRealHandle= netSdk.CLIENT_RealPlayEx(loginHandle, 0, null, 0);
        if(lRealHandle.longValue()!=0){
        	System.out.println("realplay success");
        	netSdk.CLIENT_SetRealDataCallBackEx(lRealHandle, CbfRealDataCallBackEx.getInstance(),null, 31);
        	// 订阅智能事件
        	AttachEventRealLoadPic();
        }
	}
	
	public static void StopRealPlay(){
		// 先退订智能事件
		DetachEventRealLoadPic();
		if(netSdk.CLIENT_StopRealPlayEx(lRealHandle)){
			System.out.println("StopRealPlay success");
		}
	}
	public static void LoginOut(){
		System.out.println("End Test");
		
		// 先退订智能事件
		DetachEventRealLoadPic();
		
		if( loginHandle.longValue() != 0)
		{
			netSdk.CLIENT_Logout(loginHandle);
		}
		System.out.println("See You...");
		
		netSdk.CLIENT_Cleanup();
		System.exit(0);
	}
	
	 public static void RunTest(){
			CaseMenu menu=new CaseMenu();
			menu.addItem((new CaseMenu.Item(new RealplayEx() , "realplay" , "realplay")));
			menu.addItem((new CaseMenu.Item(new RealplayEx() , "StopRealPlay" , "StopRealPlay")));
			menu.run();
		}
	 /**
     * 设备断线回调
     */
    private static class DisConnectCallBack implements NetSDKLib.fDisConnect {

        private DisConnectCallBack() {
        }

        private static class CallBackHolder {
            private static DisConnectCallBack instance = new DisConnectCallBack();
        }

        public static DisConnectCallBack getInstance() {
            return CallBackHolder.instance;
        }

        public void invoke(NetSDKLib.LLong lLoginID, String pchDVRIP, int nDVRPort, Pointer dwUser) {
            System.out.printf("Device[%s] Port[%d] DisConnect!\n", pchDVRIP, nDVRPort);
        }
    }
    
    /**
     * 设备重连回调
     */
    private static class HaveReConnectCallBack implements NetSDKLib.fHaveReConnect {
        private HaveReConnectCallBack() {
        }

        private static class CallBackHolder {
            private static HaveReConnectCallBack instance = new HaveReConnectCallBack();
        }

        public static HaveReConnectCallBack getInstance() {
            return CallBackHolder.instance;
        }

        public void invoke(NetSDKLib.LLong m_hLoginHandle, String pchDVRIP, int nDVRPort, Pointer dwUser) {
            System.out.printf("ReConnect Device[%s] Port[%d]\n", pchDVRIP, nDVRPort);

        }
    }
    
    /**
     * 实时预览数据回调函数--扩展(pBuffer内存由SDK内部申请释放)
     */
    private static class CbfRealDataCallBackEx implements NetSDKLib.fRealDataCallBackEx {
        private CbfRealDataCallBackEx() {
        }

        private static class CallBackHolder {
            private static CbfRealDataCallBackEx instance = new CbfRealDataCallBackEx();
        }

        public static CbfRealDataCallBackEx getInstance() {
            return CallBackHolder.instance;
        }

		@Override
		public void invoke(LLong lRealHandle, int dwDataType, Pointer pBuffer,
				int dwBufSize, int param, Pointer dwUser) {
			int bInput=0;
			if(0 != lRealHandle.longValue())
			{
				switch(dwDataType) {
				case 0:
					System.out.println("码流大小为" + dwBufSize + "\n" + "码流类型为原始音视频混合数据");					
					break;
				case 1:
					//标准视频数据
					
					break;
				case 2:
					//yuv 数据
					
					break;
				case 3:
					//pcm 音频数据
					
					break;
				case 4:
					//原始音频数据
					
					break;
				default:
					break;
				}	
			}
		}
    }
    
    /**
     * 订阅智能事件
     */
    public static void AttachEventRealLoadPic() {
        // 先退订，设备不会对重复订阅作校验，重复订阅后会有重复的事件返回
        DetachEventRealLoadPic();
        
        // 需要图片
        int bNeedPicture = 1;
        // 逻辑通道号，这里使用 -1 表示所有通道
        int channelId = -1;
        
        m_attachHandle = netSdk.CLIENT_RealLoadPictureEx(loginHandle, channelId, EVENT_IVS_OPEN_INTELLI,
                bNeedPicture, AnalyzerDataCB.getInstance(), null, null);
        if (m_attachHandle.longValue() != 0) {
            System.out.printf("CLIENT_RealLoadPictureEx Success, 智能事件订阅句柄: %d\n", m_attachHandle.longValue());
        } else {
            System.out.printf("CLIENT_RealLoadPictureEx Failed! 错误码: %s\n", ToolKits.getErrorCodePrint());
        }
    }

    /**
     * 退订智能事件
     */
    public static void DetachEventRealLoadPic() {
        if (m_attachHandle.longValue() != 0) {
            boolean ret = netSdk.CLIENT_StopLoadPic(m_attachHandle);
            if (ret) {
                System.out.println("CLIENT_StopLoadPic Success");
            } else {
                System.err.println("CLIENT_StopLoadPic Failed!");
            }
            m_attachHandle.setValue(0);
        }
    }

    /**
     * 智能事件回调
     */
    public static class AnalyzerDataCB implements NetSDKLib.fAnalyzerDataCallBack {
        private static AnalyzerDataCB instance = new AnalyzerDataCB();

        private AnalyzerDataCB() {
        }

        public static AnalyzerDataCB getInstance() {
            return instance;
        }

        @Override
        public int invoke(LLong lAnalyzerHandle, int dwAlarmType, Pointer pAlarmInfo, Pointer pBuffer, int dwBufSize,
                          Pointer dwUser, int nSequence, Pointer reserved) {
            if (lAnalyzerHandle == null || lAnalyzerHandle.longValue() == 0) {
                return -1;
            }

            switch (dwAlarmType) {
                case EVENT_IVS_OPEN_INTELLI: { // 开放智能事件
                    System.out.println("\n========== 收到开放智能事件 ==========");
                    System.out.println("事件类型: EVENT_IVS_OPEN_INTELLI");

                    // 获取事件信息
                    DEV_EVENT_OPEN_INTELLI_INFO msg = new DEV_EVENT_OPEN_INTELLI_INFO();
                    ToolKits.GetPointerData(pAlarmInfo, msg);

                    // 通道号
                    int nChannelID = msg.nChannelID;
                    System.out.println("通道号: " + nChannelID);

                    // 0:脉冲,1:开始, 2:停止
                    int action = msg.nAction;
                    System.out.println("动作类型: " + action + " (0:脉冲, 1:开始, 2:停止)");

                    // 所属开放算法的Id
                    byte[] szOpenCode = msg.szOpenCode;
                    String openCode = new String(szOpenCode).trim();
                    System.out.println("开放算法ID: " + openCode);

                    // 所属开放算法的名称
                    byte[] szOpenName = msg.szOpenName;
                    String openName = new String(szOpenName).trim();
                    System.out.println("开放算法名称: " + openName);

                    // 所属开放算法的规则类型
                    byte[] szRuleType = msg.szRuleType;
                    String ruleType = new String(szRuleType).trim();
                    System.out.println("规则类型: " + ruleType);

                    Pointer pstuOpenData = msg.pstuOpenData;

                    // 根据规则类型处理不同的事件
                    if ("CrossLineDetection".equals(ruleType)) { // 拌线入侵
                        System.out.println("  -> 拌线入侵事件");
                        NetSDKLib.DEV_EVENT_CROSSLINE_INFO info = new NetSDKLib.DEV_EVENT_CROSSLINE_INFO();
                        ToolKits.GetPointerData(pstuOpenData, info);
                        System.out.println("    事件名称: " + new String(info.szName).trim());
                        System.out.println("    UTC时间: " + info.UTC.toStringTime());
                    } else if ("GenealAttitude".equals(ruleType)) { // 通用姿态行为事件
                        System.out.println("  -> 通用姿态行为事件");
                        DEV_EVENT_GENEAL_ATTITUDE_INFO info = new DEV_EVENT_GENEAL_ATTITUDE_INFO();
                        ToolKits.GetPointerData(pstuOpenData, info);
                        System.out.println("    事件名称: " + new String(info.szName).trim());
                        System.out.println("    UTC时间: " + info.stuUTC.toStringTime());
                        System.out.println("    姿态类型: " + info.emAttitudeType);
                    } else if ("CrossRegionDetection".equals(ruleType)) { // 区域入侵
                        System.out.println("  -> 区域入侵事件");
                        NetSDKLib.DEV_EVENT_CROSSREGION_INFO info = new NetSDKLib.DEV_EVENT_CROSSREGION_INFO();
                        ToolKits.GetPointerData(pstuOpenData, info);
                        System.out.println("    事件名称: " + new String(info.szName).trim());
                        System.out.println("    UTC时间: " + info.UTC.toStringTime());
                    } else if ("StayDetection".equals(ruleType)) { // 滞留检测
                        System.out.println("  -> 滞留检测事件");
                        NetSDKLib.DEV_EVENT_STAY_INFO info = new NetSDKLib.DEV_EVENT_STAY_INFO();
                        ToolKits.GetPointerData(pstuOpenData, info);
                        System.out.println("    事件名称: " + new String(info.szName).trim());
                        System.out.println("    UTC时间: " + info.UTC.toStringTime());
                    } else if ("ObjectNumDetection".equals(ruleType)) { // 数量统计
                        System.out.println("  -> 数量统计事件");
                        DEV_EVENT_OBJECT_NUM_DETECTION_INFO info = new DEV_EVENT_OBJECT_NUM_DETECTION_INFO();
                        ToolKits.GetPointerData(pstuOpenData, info);
                        System.out.println("    事件名称: " + new String(info.szName).trim());
                        System.out.println("    UTC时间: " + info.stuUTC.toStringTime());
                        System.out.println("    数量: " + info.nNumber);
                    } else {
                        System.out.println("  -> 其他智能事件");
                    }

                    break;
                }
                default:
                    System.out.println("其他事件: " + dwAlarmType);
                    break;
            }
            return 0;
        }
    }

    public static void main(String []args){
    	RealplayEx XM=new RealplayEx();
        String ip = "172.23.12.231";
        int port = 37777;
        String username = "admin";
        String password = "admin123";
        Scanner scanner = new Scanner(System.in);
        String defaultConfig = "ip:%s,port:%d,username:%s,password:%s,需要修改吗?(y/n)";
        defaultConfig = String.format(defaultConfig, ip, port, username, password);
        System.out.println(defaultConfig);
        String answer = "";
        do {
            answer = scanner.nextLine();
            if ("y".equalsIgnoreCase(answer) || "yes".equalsIgnoreCase(answer)) {
                System.out.println("please input ip");
                ip = scanner.nextLine().trim();
                System.out.println("please input port:");
                port = Integer.parseInt(scanner.nextLine());
                System.out.println("please input username:");
                username = scanner.nextLine().trim();
                System.out.println("please input password:");
                password = scanner.nextLine().trim();
                break;
            } else if ("n".equalsIgnoreCase(answer) || "no".equalsIgnoreCase(answer)) {
                break;
            }
            System.out.println("please input the right word.y/yes/n/no,try again.");
        } while (!(answer.equalsIgnoreCase("y")
                || answer.equalsIgnoreCase("yes")
                || answer.equalsIgnoreCase("no")
                || answer.equalsIgnoreCase("n")));

    	XM.InitTest();
        XM.Login(ip,port,username,password);
	    XM.RunTest();
	    XM.LoginOut();
    }
}
