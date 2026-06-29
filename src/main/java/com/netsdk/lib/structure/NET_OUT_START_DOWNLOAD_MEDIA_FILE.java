package com.netsdk.lib.structure;
import com.netsdk.lib.NetSDKLib;
/**
 * CLIENT_StartSubBizDownloadMediaFile 接口输出参数
*/
public class NET_OUT_START_DOWNLOAD_MEDIA_FILE extends NetSDKLib.SdkStructure
{
    /**
     * 结构体大小
    */
    public int              dwSize;

    public NET_OUT_START_DOWNLOAD_MEDIA_FILE() {
        this.dwSize = this.size();
    }
}

