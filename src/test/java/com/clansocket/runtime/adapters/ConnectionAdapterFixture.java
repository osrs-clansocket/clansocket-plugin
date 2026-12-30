/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.adapters;

import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.lang.reflect.Proxy;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

import com.clansocket.core.config.SocketConfig;
import com.clansocket.runtime.writers.PresetWriter;
import com.google.inject.Guice;

import net.runelite.api.Client;
import okhttp3.OkHttpClient;

public final class ConnectionAdapterFixture implements AutoCloseable
{
	private final ServerSocket server;
	private final BlockingQueue<String> received = new LinkedBlockingQueue<>();
	private final Semaphore joined = new Semaphore(0);
	private volatile Socket client;
	private volatile Exception failure;

	public ConnectionAdapterFixture() throws IOException
	{
		server = new ServerSocket(0, 1, InetAddress.getLoopbackAddress());
		final Thread accepting = new Thread(this::serve, "connection-fixture");
		accepting.setDaemon(true);
		accepting.start();
	}

	public static SocketAdapter adapter(final ScheduledExecutorService executor)
	{
		final Client client = (Client) Proxy.newProxyInstance(Client.class.getClassLoader(),
		        new Class<?>[] {Client.class}, (proxy, method, arguments) -> null);
		return Guice.createInjector(binder ->
		{
			binder.bind(Client.class).toInstance(client);
			binder.bind(OkHttpClient.class).toInstance(new OkHttpClient());
			binder.bind(ScheduledExecutorService.class).toInstance(executor);
			binder.bind(PresetWriter.class).toInstance(new PresetWriter(null, null));
			binder.bind(SocketConfig.class).toInstance(new SocketConfig()
			{
			});
		}).getInstance(SocketAdapter.class);
	}

	public String url()
	{
		return "ws://127.0.0.1:" + server.getLocalPort() + "/data";
	}

	public String next(final long timeoutMs) throws InterruptedException
	{
		return received.poll(timeoutMs, TimeUnit.MILLISECONDS);
	}

	public void join(final long timeoutMs) throws InterruptedException
	{
		if (!isJoined(timeoutMs))
		{
			throw new AssertionError("no connection within " + timeoutMs + " ms", failure);
		}
	}

	public boolean isJoined(final long withinMs) throws InterruptedException
	{
		return joined.tryAcquire(withinMs, TimeUnit.MILLISECONDS);
	}

	public synchronized void send(final String text) throws IOException
	{
		frame(client.getOutputStream(), 0x1, text.getBytes(StandardCharsets.UTF_8));
	}

	public void drop() throws IOException
	{
		client.close();
	}

	public synchronized void closeCleanly() throws IOException
	{
		frame(client.getOutputStream(), 0x8, new byte[] {0x03, (byte) 0xE8});
	}

	@Override
	public void close() throws IOException
	{
		server.close();
	}

	private void serve()
	{
		while (!server.isClosed())
		{
			try
			{
				client = server.accept();
				handshake(client);
				joined.release();
				final DataInputStream in = new DataInputStream(client.getInputStream());
				boolean open = true;
				while (open)
				{
					open = read(in);
				}
			}
			catch (IOException | NoSuchAlgorithmException ended)
			{
				failure = ended;
			}
		}
	}

	private static void handshake(final Socket socket) throws IOException, NoSuchAlgorithmException
	{
		final BufferedReader lines = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII));
		String key = "";
		for (String line = lines.readLine(); line != null && !line.isEmpty(); line = lines.readLine())
		{
			if (line.toLowerCase().startsWith("sec-websocket-key:"))
			{
				key = line.substring(line.indexOf(':') + 1).trim();
			}
		}
		final byte[] hashed = MessageDigest.getInstance("SHA-1")
			.digest((key + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11").getBytes(StandardCharsets.US_ASCII));
		final String reply = "HTTP/1.1 101 Switching Protocols\r\nUpgrade: websocket\r\nConnection: Upgrade\r\n"
			+ "Sec-WebSocket-Accept: " + Base64.getEncoder().encodeToString(hashed) + "\r\n\r\n";
		socket.getOutputStream().write(reply.getBytes(StandardCharsets.US_ASCII));
		socket.getOutputStream().flush();
	}

	private boolean read(final DataInputStream in) throws IOException
	{
		final int head = in.readUnsignedByte();
		final int sized = in.readUnsignedByte();
		final int short7 = sized & 0x7F;
		final long length = short7 == 126 ? in.readUnsignedShort() : short7 == 127 ? in.readLong() : short7;
		final byte[] mask = new byte[4];
		if ((sized & 0x80) != 0)
		{
			in.readFully(mask);
		}
		final byte[] payload = new byte[(int) length];
		in.readFully(payload);
		for (int i = 0; i < payload.length; i++)
		{
			payload[i] ^= mask[i % 4];
		}
		return answer(head & 0x0F, payload);
	}

	private boolean answer(final int opcode, final byte[] payload) throws IOException
	{
		if (opcode == 0x1)
		{
			received.offer(new String(payload, StandardCharsets.UTF_8));
		}
		else if (opcode == 0x9)
		{
			synchronized (this)
			{
				frame(client.getOutputStream(), 0xA, payload);
			}
		}
		return opcode != 0x8;
	}

	private static void frame(final OutputStream out, final int opcode, final byte[] payload) throws IOException
	{
		out.write(0x80 | opcode);
		if (payload.length < 126)
		{
			out.write(payload.length);
		}
		else
		{
			out.write(126);
			out.write(payload.length >>> 8);
			out.write(payload.length & 0xFF);
		}
		out.write(payload);
		out.flush();
	}
}
