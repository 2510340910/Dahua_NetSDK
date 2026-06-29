package com.netsdk.demo.frame;


import com.netsdk.lib.NetSDKLib;
import com.netsdk.lib.NetSDKLib.LLong;
import com.netsdk.lib.NetSDKLib.NET_DEVICEINFO_Ex;
import com.netsdk.lib.ToolKits;
import com.netsdk.lib.enumeration.ENUMERROR;
import com.netsdk.lib.structure.DEV_EVENT_GENEAL_ATTITUDE_INFO;
import com.netsdk.lib.structure.DEV_EVENT_OBJECT_NUM_DETECTION_INFO;
import com.netsdk.lib.structure.DEV_EVENT_OPEN_INTELLI_INFO;
import com.sun.jna.Memory;
import com.sun.jna.Pointer;
import com.sun.jna.ptr.IntByReference;

import java.io.File;
import java.util.Scanner;

import static com.netsdk.lib.NetSDKLib.EVENT_IVS_OPEN_INTELLI;
import static com.netsdk.lib.NetSDKLib.EVENT_IVS_ALL;

/**
 * 主动注册控制台 Demo
 * 演示 CLIENT_ListenServer 开启监听和 CLIENT_StopListenServer 结束监听的使用
 */
public class AutoRegisterConsole {

    public static final NetSDKLib netSdk = NetSDKLib.NETSDK_INSTANCE;

    // 监听服务句柄
    public static LLong m_hListenHandle = new LLong(0);

    // 设备信息
    public static NET_DEVICEINFO_Ex m_stDeviceInfo = new NET_DEVICEINFO_Ex();

    // 登录句柄
    public static LLong m_hLoginHandle = new LLong(0);

    // 智能事件订阅句柄
    public static LLong m_attachHandle = new LLong(0);

    // 预览句柄（拉流）
    public static LLong m_hRealHandle = new LLong(0);

    // 服务器地址配置（用于监听方式）
    private static String serverIpAddr = "127.0.0.1";
    private static int serverPort = 9502;
    private static String username = "admin";
    private static String password = "admin123";
    
    // 直连方式配置
    private static String deviceIp = "127.0.0.1";
    private static int devicePort = 37777;

    /**
     * 初始化 SDK
     */
    public static void InitTest() {
        // 初始化 SDK 库
        netSdk.CLIENT_Init(DisConnectCallBack.getInstance(), null);

        // 设置断线重连成功回调函数
        netSdk.CLIENT_SetAutoReconnect(HaveReConnectCallBack.getInstance(), null);

        // 打开日志，可选
        NetSDKLib.LOG_SET_PRINT_INFO setLog = new NetSDKLib.LOG_SET_PRINT_INFO();
        String logPath = System.getProperty("user.dir") + File.separator + "sdk_log" + File.separator + "sdk.log";
        setLog.bSetFilePath = 1;
        System.arraycopy(logPath.getBytes(), 0, setLog.szLogFilePath, 0, logPath.getBytes().length);
        setLog.bSetPrintStrategy = 1;
        setLog.nPrintStrategy = 0;
        if (!netSdk.CLIENT_LogOpen(setLog)) {
            System.err.println("Open SDK Log Failed!!!");
        }

        System.out.println("SDK 初始化完成");
    }

    /**
     * 开启监听
     * @return 监听句柄
     */
    public static LLong ServerStartListen() {
        System.out.println("开始开启监听...");
        System.out.println("监听地址: " + serverIpAddr + ", 端口: " + serverPort);

        m_hListenHandle = netSdk.CLIENT_ListenServer(serverIpAddr, serverPort, 1000, ServiceCB.getInstance(), null);
        if (m_hListenHandle == null || m_hListenHandle.longValue() == 0) {
            System.err.println("开启监听失败: " + ENUMERROR.getErrorMessage());
            return m_hListenHandle;
        }
        System.out.println("开启监听成功! CLIENT_ListenServer Success");
        System.out.println("监听句柄: " + m_hListenHandle.longValue());
        return m_hListenHandle;
    }

    /**
     * 结束监听
     */
    public static void ServerStopListen() {
        if (m_hListenHandle.longValue() == 0) {
            System.out.println("监听未开启，无需结束");
            return;
        }
        boolean ret = netSdk.CLIENT_StopListenServer(m_hListenHandle);
        if (!ret) {
            System.err.println("结束监听失败: " + ENUMERROR.getErrorMessage());
            return;
        }
        m_hListenHandle.setValue(0);
        System.out.println("结束监听成功! CLIENT_StopListenServer Success");
    }

    /**
     * 直连方式登录设备（参考 RealplayEx）
     * @param ip 设备 IP
     * @param port 设备端口
     * @param user 用户名
     * @param pwd 密码
     * @return 登录句柄
     */
    public static LLong DirectLogin(String ip, int port, String user, String pwd) {
        System.out.println("开始直连方式登录...");
        System.out.println("设备地址: " + ip + ":" + port);

        // 登录参数
        int nSpecCap = NetSDKLib.EM_LOGIN_SPAC_CAP_TYPE.EM_LOGIN_SPEC_CAP_TCP; // TCP直连方式
        IntByReference nError = new IntByReference(0);
        
        m_hLoginHandle = netSdk.CLIENT_LoginEx2(ip, port, user, pwd, nSpecCap, null, m_stDeviceInfo, nError);
        if (m_hLoginHandle.longValue() != 0) {
            System.out.println("直连方式登录成功!");
            System.out.println("登录句柄: " + m_hLoginHandle.longValue());
            System.out.println("设备通道数: " + m_stDeviceInfo.byChanNum);
            
            return m_hLoginHandle;
        } else {
            System.err.println("直连方式登录失败: " + ENUMERROR.getErrorMessage());
            System.err.println("错误码: 0x" + Long.toHexString(netSdk.CLIENT_GetLastError()));
            return m_hLoginHandle;
        }
    }
    
    /**
     * 主动注册登录设备
     * @param ip 设备 IP
     * @param port 设备端口
     * @param user 用户名
     * @param pwd 密码
     * @param deviceId 设备 ID (SN)
     * @return 登录句柄
     */
    public static LLong AutoRegisterLogin(String ip, int port, String user, String pwd, String deviceId) {
        System.out.println("开始主动注册登录...");
        System.out.println("设备地址: " + ip + ":" + port);

        // 输入结构体参数
        NetSDKLib.NET_IN_LOGIN_WITH_HIGHLEVEL_SECURITY pstInParam = new NetSDKLib.NET_IN_LOGIN_WITH_HIGHLEVEL_SECURITY();
        pstInParam.nPort = port;
        System.arraycopy(ip.getBytes(), 0, pstInParam.szIP, 0, ip.length());
        System.arraycopy(user.getBytes(), 0, pstInParam.szUserName, 0, user.length());
        System.arraycopy(pwd.getBytes(), 0, pstInParam.szPassword, 0, pwd.length());
        pstInParam.emSpecCap = 2; // 主动注册方式

        // 获取设备 ID 指针
        Pointer pDeviceId = ToolKits.GetGBKStringToPointer(deviceId);
        pstInParam.pCapParam = pDeviceId;

        // 输出结构体参数
        NetSDKLib.NET_OUT_LOGIN_WITH_HIGHLEVEL_SECURITY pstOutParam = new NetSDKLib.NET_OUT_LOGIN_WITH_HIGHLEVEL_SECURITY();
        pstOutParam.stuDeviceInfo = m_stDeviceInfo;

        // 登录
        m_hLoginHandle = netSdk.CLIENT_LoginWithHighLevelSecurity(pstInParam, pstOutParam);

        if (m_hLoginHandle.longValue() == 0) {
            System.err.println("主动注册登录失败: " + ENUMERROR.getErrorMessage());
            System.err.println("错误码: 0x" + Long.toHexString(netSdk.CLIENT_GetLastError()));
            return m_hLoginHandle;
        }

        System.out.println("主动注册登录成功!");
        System.out.println("登录句柄: " + m_hLoginHandle.longValue());
        System.out.println("设备通道数: " + m_stDeviceInfo.byChanNum);
        return m_hLoginHandle;
    }

    /**
     * 订阅智能事件
     * @param bNeedPicture 是否需要图片 (1:需要, 0:不需要)
     * @param channelId 通道号 (-1表示所有通道, 0-N表示具体通道)
     */
    public static void AttachEventRealLoadPic(int bNeedPicture, int channelId) {
        // 先退订，设备不会对重复订阅作校验，重复订阅后会有重复的事件返回
        DetachEventRealLoadPic();
        
        m_attachHandle = netSdk.CLIENT_RealLoadPictureEx(m_hLoginHandle, channelId, EVENT_IVS_ALL,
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
     * 开始拉流预览
     * @param channelId 通道号
     * @return 预览句柄
     */
    public static LLong StartRealPlay(int channelId) {
        System.out.println("开始拉流预览...");
        System.out.println("通道号: " + channelId);
        
        // 先停止之前的预览
        StopRealPlay();
        
        m_hRealHandle = netSdk.CLIENT_RealPlayEx(m_hLoginHandle, channelId, null, 0);
        if (m_hRealHandle.longValue() != 0) {
            System.out.println("拉流预览成功!");
            System.out.println("预览句柄: " + m_hRealHandle.longValue());
            // 设置实时数据回调
            netSdk.CLIENT_SetRealDataCallBackEx(m_hRealHandle, RealDataCB.getInstance(), null, 31);
        } else {
            System.err.println("拉流预览失败: " + ENUMERROR.getErrorMessage());
            System.err.println("错误码: 0x" + Long.toHexString(netSdk.CLIENT_GetLastError()));
        }
        
        return m_hRealHandle;
    }

    /**
     * 停止拉流预览
     */
    public static void StopRealPlay() {
        if (m_hRealHandle.longValue() != 0) {
            if (netSdk.CLIENT_StopRealPlayEx(m_hRealHandle)) {
                System.out.println("停止拉流预览成功!");
            } else {
                System.err.println("停止拉流预览失败: " + ENUMERROR.getErrorMessage());
            }
            m_hRealHandle.setValue(0);
        }
    }

    /**
     * 登出设备
     */
    public static void Logout() {
        if (m_hLoginHandle.longValue() != 0) {
            // 先停止拉流预览
            StopRealPlay();
            // 再退订智能事件
            DetachEventRealLoadPic();
            
            boolean ret = netSdk.CLIENT_Logout(m_hLoginHandle);
            if (ret) {
                System.out.println("登出成功");
            } else {
                System.err.println("登出失败: " + ENUMERROR.getErrorMessage());
            }
            m_hLoginHandle.setValue(0);
        }
    }

    /**
     * 退出清理
     */
    public static void Cleanup() {
        System.out.println("清理资源...");
        Logout();
        ServerStopListen();
        netSdk.CLIENT_Cleanup();
        System.out.println("See You...");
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

    /**
     * 获取已添加的设备信息
     */
    public static boolean getAllDeviceInfo() {
        String[] deviceIDs = null;//设备id列表为空，默认查全部
        //String[] deviceIDs = { "CXbGbmlFA1E8GQ7A6P1C9R" };
        return GetDeviceInfo(deviceIDs);
    }

    public static boolean GetDeviceInfo(String[] deviceIDs) { 	// 获取已添加的设备信息

        NetSDKLib.NET_IN_GET_DEVICE_LIST_INFO pstInParam = new NetSDKLib.NET_IN_GET_DEVICE_LIST_INFO();
        NetSDKLib.NET_OUT_GET_DEVICE_LIST_INFO pstOutParam = new NetSDKLib.NET_OUT_GET_DEVICE_LIST_INFO();

        if (deviceIDs != null) {
            pstInParam.nCount = deviceIDs.length;
            for(int i = 0; i < pstInParam.nCount; i++) {
                System.arraycopy(deviceIDs[i].getBytes(), 0, pstInParam.szDeviceIDsArr[i].szDeviceID, 0, deviceIDs[i].getBytes().length);
            }
            pstOutParam.nMaxCount = pstInParam.nCount;
        }else {
            pstInParam.nCount = 0;
            pstOutParam.nMaxCount = NetSDKLib.MAX_LINK_DEVICE_NUM;
        }

        NetSDKLib.NET_GET_DEVICE_INFO[]  deviceInfo = new NetSDKLib.NET_GET_DEVICE_INFO[pstOutParam.nMaxCount];
        for(int i = 0; i < pstOutParam.nMaxCount; i++) {
            deviceInfo[i] = new NetSDKLib.NET_GET_DEVICE_INFO();
        }
        pstOutParam.pstuDeviceInfo = new Memory(deviceInfo[0].size() * pstOutParam.nMaxCount);
        pstOutParam.pstuDeviceInfo.clear(deviceInfo[0].size() * pstOutParam.nMaxCount);
        ToolKits.SetStructArrToPointerData(deviceInfo, pstOutParam.pstuDeviceInfo);  // 将数组内存拷贝到Pointer

        boolean bRet = netSdk.CLIENT_GetDeviceInfo(m_hLoginHandle, pstInParam, pstOutParam, 3000);
        if(!bRet)
        {
            System.err.printf("GetDeviceInfo Fail.Last Error[0x%x]\n", netSdk.CLIENT_GetLastError());
            return false;
        }

        ToolKits.GetPointerDataToStructArr(pstOutParam.pstuDeviceInfo, deviceInfo); // 将 Pointer 的内容 输出到   数组
        for (int i = 0; i < pstOutParam.nRetCount; i++)
        {
            System.out.println("设备ID:" + new String(deviceInfo[i].szDeviceID).trim());
            System.out.println("url:" + new String(deviceInfo[i].szUrl).trim());
            System.out.println("设备序列号:" + new String(deviceInfo[i].szSerialNo).trim());
            System.out.println("设备类型:" + new String(deviceInfo[i].szDeviceType).trim());
            System.out.println();
        }
        return true;
    }

    /**
     * 显示菜单
     */
    public static void ShowMenu() {
        System.out.println("\n========== 主动注册控制台 Demo ==========");
        System.out.println("1. 直连方式登录设备");
        System.out.println("2. 开启监听 (ServerStartListen)");
        System.out.println("3. 结束监听 (ServerStopListen)");
        System.out.println("4. 主动注册登录设备");
        System.out.println("5. 订阅智能事件");
        System.out.println("6. 退订智能事件");
        System.out.println("7. 开始拉流预览");
        System.out.println("8. 停止拉流预览");
        System.out.println("9. 获取已添加的设备状态");
        System.out.println("10. 查看当前状态");
        System.out.println("11. 设置服务器地址");
        System.out.println("12. 设置直连设备地址");
        System.out.println("13. 登出设备");
        System.out.println("0. 退出");
        System.out.println("========================================");
    }

    /**
     * 设置服务器地址（用于监听方式）
     */
    public static void SetServerAddress(Scanner scanner) {
        System.out.print("请输入服务器 IP (当前: " + serverIpAddr + "): ");
        String newIp = scanner.nextLine().trim();
        if (!newIp.isEmpty()) {
            serverIpAddr = newIp;
        }

        System.out.print("请输入服务器端口 (当前: " + serverPort + "): ");
        String portStr = scanner.nextLine().trim();
        if (!portStr.isEmpty()) {
            try {
                serverPort = Integer.parseInt(portStr);
            } catch (NumberFormatException e) {
                System.err.println("端口号格式错误，使用默认值");
            }
        }

        System.out.println("服务器地址已设置: " + serverIpAddr + ":" + serverPort);
    }
    
    /**
     * 设置直连设备地址
     */
    public static void SetDeviceAddress(Scanner scanner) {
        System.out.print("请输入设备 IP (当前: " + deviceIp + "): ");
        String newIp = scanner.nextLine().trim();
        if (!newIp.isEmpty()) {
            deviceIp = newIp;
        }

        System.out.print("请输入设备端口 (当前: " + devicePort + "): ");
        String portStr = scanner.nextLine().trim();
        if (!portStr.isEmpty()) {
            try {
                devicePort = Integer.parseInt(portStr);
            } catch (NumberFormatException e) {
                System.err.println("端口号格式错误，使用默认值");
            }
        }

        System.out.println("设备地址已设置: " + deviceIp + ":" + devicePort);
    }

    /**
     * 查看当前状态
     */
    public static void ShowStatus() {
        System.out.println("\n========== 当前状态 ==========");
        System.out.println("监听句柄: " + m_hListenHandle.longValue());
        System.out.println("登录句柄: " + m_hLoginHandle.longValue());
        System.out.println("拉流句柄: " + m_hRealHandle.longValue());
        System.out.println("服务器地址(监听): " + serverIpAddr + ":" + serverPort);
        System.out.println("设备地址(直连): " + deviceIp + ":" + devicePort);
        System.out.println("用户名: " + username);
        System.out.println("================================");
    }

    /**
     * 设备断线回调
     */
    private static class DisConnectCallBack implements NetSDKLib.fDisConnect {
        private static DisConnectCallBack instance = new DisConnectCallBack();

        private DisConnectCallBack() {
        }

        public static DisConnectCallBack getInstance() {
            return instance;
        }

        public void invoke(LLong lLoginID, String pchDVRIP, int nDVRPort, Pointer dwUser) {
            System.out.printf("设备断线: [%s:%d]\n", pchDVRIP, nDVRPort);
        }
    }

    /**
     * 设备重连回调
     */
    private static class HaveReConnectCallBack implements NetSDKLib.fHaveReConnect {
        private static HaveReConnectCallBack instance = new HaveReConnectCallBack();

        private HaveReConnectCallBack() {
        }

        public static HaveReConnectCallBack getInstance() {
            return instance;
        }

        public void invoke(LLong lLoginID, String pchDVRIP, int nDVRPort, Pointer dwUser) {
            System.out.printf("设备重连: [%s:%d]\n", pchDVRIP, nDVRPort);
        }
    }

    /**
     * 拉流实时数据回调函数
     */
    private static class RealDataCB implements NetSDKLib.fRealDataCallBackEx {
        private static RealDataCB instance = new RealDataCB();

        private RealDataCB() {
        }

        public static RealDataCB getInstance() {
            return instance;
        }

        @Override
        public void invoke(LLong lRealHandle, int dwDataType, Pointer pBuffer, int dwBufSize, int param, Pointer dwUser) {
            if (lRealHandle.longValue() != 0) {
                switch (dwDataType) {
                    case 0:
                        System.out.println("码流大小为 " + dwBufSize + "，码流类型为原始音视频混合数据");
                        break;
                    case 1:
                        // 标准视频数据
                        break;
                    case 2:
                        // yuv 数据
                        break;
                    case 3:
                        // pcm 音频数据
                        break;
                    case 4:
                        // 原始音频数据
                        break;
                    default:
                        break;
                }
            }
        }
    }

    /**
     * 监听回调
     */
    public static class ServiceCB implements NetSDKLib.fServiceCallBack {
        private static ServiceCB instance = new ServiceCB();

        private ServiceCB() {
        }

        public static ServiceCB getInstance() {
            return instance;
        }

        @Override
        public int invoke(LLong lHandle, final String pIp, final int wPort,
                          int lCommand, Pointer pParam, int dwParamLen,
                          Pointer dwUserData) {
            System.out.println("\n========== 收到注册设备信息 ==========");
            System.out.println("设备地址: " + pIp + ", 端口: " + wPort);

            // 将 pParam 转换为 SN
            byte[] buf = new byte[dwParamLen];
            pParam.read(0, buf, 0, dwParamLen);
            final String sn = new String(buf).trim();
            System.out.println("设备 SN: " + sn);

            // 自动登录设备
            new Thread(() -> {
                AutoRegisterLogin(pIp, wPort, username, password, sn);
            }).start();

            return 0;
        }
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        // 初始化 SDK
        InitTest();

        // 显示初始菜单
        ShowMenu();

        while (true) {
            System.out.print("\n请选择操作: ");
            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1": {
                    // 直连方式登录 - 询问用户名和密码
                    System.out.println("使用直连方式登录设备...");
                    System.out.print("请输入设备 IP (当前: " + deviceIp + "): ");
                    String ip = scanner.nextLine().trim();
                    if (ip.isEmpty()) ip = deviceIp;
                    
                    System.out.print("请输入设备端口 (当前: " + devicePort + "): ");
                    String portStr = scanner.nextLine().trim();
                    int port = devicePort;
                    if (!portStr.isEmpty()) {
                        try {
                            port = Integer.parseInt(portStr);
                        } catch (NumberFormatException e) {
                            System.err.println("端口号格式错误，使用默认值");
                        }
                    }
                    
                    System.out.print("请输入用户名 (当前: " + username + "): ");
                    String user = scanner.nextLine().trim();
                    if (user.isEmpty()) user = username;
                    
                    System.out.print("请输入密码 (当前: " + password + "): ");
                    String pwd = scanner.nextLine().trim();
                    if (pwd.isEmpty()) pwd = password;
                    
                    DirectLogin(ip, port, user, pwd);
                    ShowMenu();
                    break;
                }
                case "2":
                    ServerStartListen();
                    ShowMenu();
                    break;
                case "3":
                    ServerStopListen();
                    ShowMenu();
                    break;
                case "4": {
                    // 主动注册登录
                    System.out.print("请输入设备 IP (默认: 127.0.0.1): ");
                    String ip = scanner.nextLine().trim();
                    if (ip.isEmpty()) ip = "127.0.0.1";

                    System.out.print("请输入设备端口 (默认: 37777): ");
                    String portStr = scanner.nextLine().trim();
                    int port = 37777;
                    if (!portStr.isEmpty()) {
                        try {
                            port = Integer.parseInt(portStr);
                        } catch (NumberFormatException e) {
                            System.err.println("端口号格式错误，使用默认值");
                        }
                    }

                    System.out.print("请输入用户名 (默认: admin): ");
                    String user = scanner.nextLine().trim();
                    if (user.isEmpty()) user = username;

                    System.out.print("请输入密码 (默认: admin123): ");
                    String pwd = scanner.nextLine().trim();
                    if (pwd.isEmpty()) pwd = password;

                    System.out.print("请输入设备 SN: ");
                    String sn = scanner.nextLine().trim();
                    if (sn.isEmpty()) {
                        System.err.println("设备 SN 不能为空");
                        ShowMenu();
                        break;
                    }

                    AutoRegisterLogin(ip, port, user, pwd, sn);
                    ShowMenu();
                    break;
                }
                case "5": {
                    // 订阅智能事件 - 询问是否需要图片和通道号
                    System.out.println("订阅智能事件...");
                    System.out.print("是否需要图片? (1:需要, 0:不需要, 默认: 1): ");
                    String pictureStr = scanner.nextLine().trim();
                    int bNeedPicture = 1;
                    if (!pictureStr.isEmpty()) {
                        try {
                            bNeedPicture = Integer.parseInt(pictureStr);
                            if (bNeedPicture < 0 || bNeedPicture > 1) {
                                bNeedPicture = 1;
                            }
                        } catch (NumberFormatException e) {
                            System.err.println("输入错误，使用默认值 1");
                        }
                    }
                    
                    System.out.print("请输入通道号 (-1表示所有通道, 0-N表示具体通道, 默认: -1): ");
                    String channelStr = scanner.nextLine().trim();
                    int channelId = -1;
                    if (!channelStr.isEmpty()) {
                        try {
                            channelId = Integer.parseInt(channelStr);
                        } catch (NumberFormatException e) {
                            System.err.println("输入错误，使用默认值 -1");
                        }
                    }
                    
                    AttachEventRealLoadPic(bNeedPicture, channelId);
                    ShowMenu();
                    break;
                }
                case "6":
                    DetachEventRealLoadPic();
                    ShowMenu();
                    break;
                case "7":
                    StartRealPlay(0);
                    ShowMenu();
                    break;
                case "8":
                    StopRealPlay();
                    ShowMenu();
                    break;
                case "9":
                    getAllDeviceInfo();
                    ShowMenu();
                    break;
                case "10":
                    ShowStatus();
                    ShowMenu();
                    break;
                case "11":
                    SetServerAddress(scanner);
                    ShowMenu();
                    break;
                case "12":
                    SetDeviceAddress(scanner);
                    ShowMenu();
                    break;
                case "13":
                    Logout();
                    ShowMenu();
                    break;
                case "0":
                    Cleanup();
                    scanner.close();
                    System.exit(0);
                    break;
                default:
                    System.out.println("无效的选择，请重新输入");
                    ShowMenu();
                    break;
            }
        }
    }
}
