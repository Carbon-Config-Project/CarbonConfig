package carbonconfiglib.networking.snyc;

import java.io.IOException;
import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;

import carbonconfiglib.CarbonConfig;
import carbonconfiglib.api.buffer.IWriteBuffer;
import carbonconfiglib.config.ConfigEntry;
import carbonconfiglib.config.ConfigHandler;
import carbonconfiglib.impl.ReloadMode;
import carbonconfiglib.networking.ICarbonPacket;
import carbonconfiglib.networking.buffer.ReadBuffer;
import carbonconfiglib.networking.buffer.WriteBuffer;
import carbonconfiglib.utils.SyncType;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import speiger.src.collections.objects.maps.impl.hash.Object2ObjectLinkedOpenHashMap;

/**
 * Copyright 2023 Speiger, Meduris
 * 
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * 
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
public class SyncPacket implements ICarbonPacket
{
	String identifier;
	SyncType type;
	Map<String, byte[]> entries = new Object2ObjectLinkedOpenHashMap<>();
	
	public SyncPacket() {
	}
	
	public SyncPacket(String identifier, SyncType type, Map<String, byte[]> entries) {
		this.identifier = identifier;
		this.type = type;
		this.entries = entries;
	}
	
	public static SyncPacket create(ConfigHandler handler, SyncType type, boolean forceSync) {
		if(!handler.isLoaded()) return null;
		Map<String, byte[]> data = new Object2ObjectLinkedOpenHashMap<>();
		ByteBuf buf = Unpooled.buffer();
		IWriteBuffer buffer = new WriteBuffer(new PacketBuffer(buf));
		for(Map.Entry<String, ConfigEntry<?>> entry : handler.getConfig().getSyncedEntries(type).entrySet()) {
			ConfigEntry<?> value = entry.getValue();
			if(forceSync || value.hasChanged()) {
				buf.clear();
				value.serialize(buffer);
				byte[] configData = new byte[buf.writerIndex()];
				buf.readBytes(configData);
				data.put(entry.getKey(), configData);
				value.onSynced();
			}
		}
		return data.isEmpty() ? null : new SyncPacket(handler.getConfigIdentifer(), type, data);
	}
	
	@Override
	public void write(PacketBuffer buffer) throws IOException {
		buffer.writeStringToBuffer(identifier);
		buffer.writeVarIntToBuffer(type.ordinal());
		buffer.writeVarIntToBuffer(entries.size());
		for(Map.Entry<String, byte[]> entry : entries.entrySet()) {
			buffer.writeStringToBuffer(entry.getKey());
			byte[] data = entry.getValue();
			buffer.writeVarIntToBuffer(data.length);
			buffer.writeBytes(data);
		}
	}
	
	@Override
	public void read(PacketBuffer buffer) throws IOException {
		identifier = buffer.readStringFromBuffer(32767);
		type = SyncType.values()[buffer.readVarIntFromBuffer()];
		int size = buffer.readVarIntFromBuffer();
		for(int i = 0;i<size;i++) {
			String key = buffer.readStringFromBuffer(32767);
			byte[] value = new byte[buffer.readVarIntFromBuffer()];
			buffer.readBytes(value);
			entries.put(key, value);
		}
	}
	
	@Override
	public void process(EntityPlayer player) {
		ReloadMode mode = processEntry(player);
		if(mode != null) {
			player.addChatMessage(mode.getMessage());
		}
	}
	
	public ReloadMode processEntry(EntityPlayer player) {
		if(entries.isEmpty()) return null;
		if((player.worldObj.isRemote ? SyncType.SERVER_TO_CLIENT : SyncType.CLIENT_TO_SERVER) != type) return null;
		ConfigHandler cfg = CarbonConfig.CONFIGS.getConfig(identifier);
		if(cfg == null) {
			CarbonConfig.LOGGER.warn("Received packet for ["+identifier+"] which didn't exist!");
			return null;
		}
		Map<String, ConfigEntry<?>> mapped = cfg.getConfig().getSyncedEntries(type);
		boolean hasChanged = false;
		UUID owner = player.getUniqueID();
		ReloadMode mode = null;
		for(Entry<String, byte[]> dataEntry : entries.entrySet())
		{
			ConfigEntry<?> entry = mapped.get(dataEntry.getKey());
			if(entry != null)
			{
				entry.deserialize(new ReadBuffer(new PacketBuffer(Unpooled.wrappedBuffer(dataEntry.getValue()))), owner);
				if(entry.hasChanged()) {
					hasChanged = true;
					mode = ReloadMode.or(mode, entry.getReloadState());
				}
				entry.onSynced();
			}
		}
		if(hasChanged) {
			cfg.onSynced();
			cfg.saveQuietly();
			return mode;
		}
		return null;
	}
}