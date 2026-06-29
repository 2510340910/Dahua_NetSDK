package com.netsdk.lib.structure;
import com.netsdk.lib.NetSDKLib;
/**
 * CLIENT_PTZStopTour 接口输出参数
*/
public class NET_OUT_PTZ_STOP_TOUR extends NetSDKLib.SdkStructure
{
    /**
     * 结构体大小
    */
    public int              dwSize;

    public NET_OUT_PTZ_STOP_TOUR() {
        this.dwSize = this.size();
    }
}

